/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game.server;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.ProtocolException;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;

/**
 * Ce qui arrive par le WebSocket (étape W3) : le bonjour, puis les ordres du
 * joueur, confiés à sa partie ({@link GameSession}). Les méthodes tournent sur les
 * fils du réseau : elles ne touchent jamais au jeu directement.
 *
 * <p>Sans comptes (W5), chaque navigateur reçoit un nom provisoire
 * {@code joueur-N}.
 */
public class GameWebSocketHandler extends TextWebSocketHandler {
	private static final Logger logger = LoggerFactory.getLogger(GameWebSocketHandler.class);

	private final GameRegistry games;
	private final MessageCodec codec;
	private final Executor sender;
	private final ConnectionLimits limits;
	private final Clock clock;
	private final Map<String, Client> clients = new ConcurrentHashMap<>();
	private final AtomicInteger playerNumber = new AtomicInteger();

	public GameWebSocketHandler(GameRegistry games, MessageCodec codec, Executor sender) {
		this(games, codec, sender, ConnectionLimits.DEFAULT, Clock.systemUTC());
	}

	public GameWebSocketHandler(GameRegistry games, MessageCodec codec, Executor sender, ConnectionLimits limits,
	        Clock clock) {
		this.games = games;
		this.codec = codec;
		this.sender = sender;
		this.limits = limits;
		this.clock = clock;
	}

	@Override
	public void afterConnectionEstablished(WebSocketSession session) {
		var connection = new ClientConnection(session, sender);
		if (clients.size() >= limits.maxConnections()) {
			logger.warn("Too many connections, refusing client {}", session.getId());
			connection.close(CloseStatus.SERVICE_OVERLOAD);
			return;
		}
		clients.put(session.getId(),
		        new Client(connection, new MessageRate(clock, limits.messagesPerSecond())));
	}

	@Override
	protected void handleTextMessage(WebSocketSession session, TextMessage message) {
		var client = clients.get(session.getId());
		if (client == null || client.dismissed) {
			return;
		}
		if (!client.rate.allow()) {
			logger.warn("Client {} sends too many messages, disconnecting", session.getId());
			shutOut(client);
			return;
		}
		ClientMessage received;
		try {
			received = codec.decodeFromClient(message.getPayload());
		} catch (ProtocolException e) {
			// sans la pile d'erreur : un navigateur malveillant remplirait les journaux
			logger.warn("Unreadable message from client {}: {}", session.getId(), e.getMessage());
			dismiss(client, RejectionReason.UNREADABLE_MESSAGE);
			return;
		}
		if (!(received instanceof ClientMessage.Hello) && client.name == null) {
			dismiss(client, RejectionReason.HELLO_EXPECTED);
			return;
		}
		obey(client, received);
	}

	@Override
	public void handleTransportError(WebSocketSession session, Throwable exception) {
		logger.warn("Transport error with client {}", session.getId(), exception);
	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
		var client = clients.remove(session.getId());
		if (client == null || client.game == null) {
			return;
		}
		var game = client.game;
		game.gameLoop().submit(() -> game.clients().leave(client.connection));
		game.room().leave(client.name);
		games.quit(game);
	}

	private void greet(Client client, ClientMessage.Hello hello) {
		if (client.name != null) {
			dismiss(client, RejectionReason.HELLO_ALREADY_RECEIVED);
		} else if (hello.protocolVersion() != Protocol.VERSION) {
			dismiss(client, RejectionReason.OUTDATED_PAGE);
		} else {
			client.name = "joueur-" + playerNumber.incrementAndGet();
			welcome(client, games.shared());
		}
	}

	/**
	 * Le navigateur entre dans cette partie : accueil, labyrinthe, puis la salle.
	 * La partie commune se regarde seulement : sans entrer dans sa salle, il n'y
	 * obtient ni personnage ni rôle d'organisateur.
	 */
	private void welcome(Client client, GameSession game) {
		client.game = game;
		var welcome = new ServerMessage.Welcome(Protocol.VERSION, client.name);
		game.gameLoop().submit(() -> game.clients().join(client.connection, welcome));
		if (!games.isShared(game)) {
			game.room().join(client.name);
		}
	}

	/** Le navigateur quitte sa partie pour celle-ci, sans couper la liaison. */
	private void move(Client client, GameSession target) {
		var old = client.game;
		if (old == target) {
			return;
		}
		old.gameLoop().submit(() -> old.clients().leave(client.connection));
		old.room().leave(client.name);
		welcome(client, target);
	}

	/** Une partie privée où le joueur est Ladybug, lancée aussitôt. */
	private void playSolo(Client client, GameSettings settings) {
		games.openFrom(client.game).ifPresentOrElse(game -> {
			move(client, game);
			var room = game.room();
			changeSettings(client, settings, true);
			room.setLadybugCount(client.name, 1, () -> refuse(client, RejectionReason.LADYBUG_COUNT_REFUSED));
			room.expect(client.name, 1, () -> refuse(client, RejectionReason.PLAYER_COUNT_REFUSED));
			room.ready(client.name, true, () -> refuse(client, RejectionReason.CONFIRMATION_REFUSED));
			room.start(client.name, () -> refuse(client, RejectionReason.START_IMPOSSIBLE));
		}, () -> refuse(client, RejectionReason.SERVER_FULL));
	}

	/** Une session à plusieurs, dont le navigateur est l'organisateur. */
	private void createSession(Client client, ClientMessage.CreateSession request) {
		games.openFrom(client.game).ifPresentOrElse(game -> {
			move(client, game);
			changeSettings(client, request.settings(), false);
			game.room().expect(client.name, request.expectedPlayers(),
			        () -> refuse(client, RejectionReason.PLAYER_COUNT_REFUSED));
			var created = new ServerMessage.SessionCreated(games.codeOf(game));
			// après l'accueil, qui passe lui aussi par la boucle de la partie
			game.gameLoop().submit(() -> client.connection.send(new TextMessage(codec.encode(created))));
		}, () -> refuse(client, RejectionReason.SERVER_FULL));
	}

	private void changeSettings(Client client, GameSettings settings, boolean solo) {
		client.game.room().settings(client.name, settings.litLamp(), settings.startLevel(), solo,
		        () -> refuse(client, RejectionReason.SETTINGS_REFUSED));
	}

	/** Sans {@code default} : un message ajouté au protocole et oublié ici ne compile pas. */
	private void obey(Client client, ClientMessage message) {
		switch (message) {
		case ClientMessage.Hello hello -> greet(client, hello);
		case ClientMessage.Move move -> client.game.controller().move(client.name, move.direction());
		case ClientMessage.ChooseCharacter choice -> client.game.room().choose(client.name, choice.character(),
		        () -> refuse(client, RejectionReason.CHARACTER_UNAVAILABLE));
		case ClientMessage.ExpectPlayers expected -> client.game.room().expect(client.name, expected.count(),
		        () -> refuse(client, RejectionReason.PLAYER_COUNT_REFUSED));
		case ClientMessage.SetLadybugCount count -> client.game.room().setLadybugCount(client.name, count.count(),
		        () -> refuse(client, RejectionReason.LADYBUG_COUNT_REFUSED));
		case ClientMessage.Start start -> client.game.room().start(client.name,
		        () -> refuse(client, RejectionReason.START_IMPOSSIBLE));
		case ClientMessage.Ready confirmation -> client.game.room().ready(client.name, confirmation.ready(),
		        () -> refuse(client, RejectionReason.CONFIRMATION_REFUSED));
		case ClientMessage.PlaySolo solo -> playSolo(client, solo.settings());
		case ClientMessage.CreateSession request -> createSession(client, request);
		case ClientMessage.JoinSession request -> joinSession(client, request.code());
		case ClientMessage.Leave leave -> move(client, games.sharedFrom(client.game));
		case ClientMessage.ChangeSettings change -> changeSettings(client, change.settings(), false);
		}
	}

	private void joinSession(Client client, String code) {
		games.joinFrom(client.game, code).ifPresentOrElse(game -> move(client, game), () -> unknownCode(client));
	}

	/** Une demande refusée : le joueur reste connecté. */
	private void refuse(Client client, RejectionReason reason) {
		client.connection.send(new TextMessage(codec.encode(new ServerMessage.Rejected(reason))));
	}

	/** Une connexion refusée : le motif, puis la fermeture. */
	private void dismiss(Client client, RejectionReason reason) {
		refuse(client, reason);
		shutOut(client);
	}

	/** Un code de session inconnu : refusé, et coupé s'il en essaie trop (devinettes). */
	private void unknownCode(Client client) {
		refuse(client, RejectionReason.UNKNOWN_SESSION);
		if (client.unknownCodes.incrementAndGet() > limits.unknownCodes()) {
			logger.warn("A client tries too many session codes, disconnecting");
			shutOut(client);
		}
	}

	private void shutOut(Client client) {
		client.dismissed = true;
		client.connection.close(CloseStatus.POLICY_VIOLATION);
	}

	/** Ce que le serveur sait d'un navigateur connecté. */
	private static final class Client {
		private final ClientConnection connection;
		private final MessageRate rate;
		private final AtomicInteger unknownCodes = new AtomicInteger();
		private volatile String name;
		private volatile GameSession game;
		private volatile boolean dismissed;

		private Client(ClientConnection connection, MessageRate rate) {
			this.connection = connection;
			this.rate = rate;
		}
	}
}
