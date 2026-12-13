package com.kycox.game.server;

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
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.ProtocolException;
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
	private final Map<String, Client> clients = new ConcurrentHashMap<>();
	private final AtomicInteger playerNumber = new AtomicInteger();

	public GameWebSocketHandler(GameRegistry games, MessageCodec codec, Executor sender) {
		this.games = games;
		this.codec = codec;
		this.sender = sender;
	}

	@Override
	public void afterConnectionEstablished(WebSocketSession session) {
		clients.put(session.getId(), new Client(new ClientConnection(session, sender)));
	}

	@Override
	protected void handleTextMessage(WebSocketSession session, TextMessage message) {
		var client = clients.get(session.getId());
		if (client == null || client.dismissed) {
			return;
		}
		ClientMessage received;
		try {
			received = codec.decodeFromClient(message.getPayload());
		} catch (ProtocolException e) {
			logger.warn("Unreadable message from client {}", session.getId(), e);
			dismiss(client, "Message illisible");
			return;
		}
		if (received instanceof ClientMessage.Hello hello) {
			greet(client, hello);
		} else if (client.name == null) {
			dismiss(client, "Bonjour attendu");
		} else {
			obey(client, received);
		}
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
			dismiss(client, "Bonjour déjà reçu");
		} else if (hello.protocolVersion() != Protocol.VERSION) {
			dismiss(client, "Version du protocole attendue : " + Protocol.VERSION);
		} else {
			games.joinShared().ifPresentOrElse(game -> enter(client, game), () -> dismiss(client, "Serveur complet"));
		}
	}

	private void enter(Client client, GameSession game) {
		client.name = "joueur-" + playerNumber.incrementAndGet();
		client.game = game;
		var welcome = new ServerMessage.Welcome(Protocol.VERSION, client.name);
		game.gameLoop().submit(() -> game.clients().join(client.connection, welcome));
		game.room().join(client.name);
	}

	private void obey(Client client, ClientMessage message) {
		var room = client.game.room();
		if (message instanceof ClientMessage.Move move) {
			client.game.controller().move(client.name, move.direction());
		} else if (message instanceof ClientMessage.ChooseCharacter choice) {
			room.choose(client.name, choice.character(), () -> refuse(client, "Personnage indisponible"));
		} else if (message instanceof ClientMessage.ExpectPlayers expected) {
			room.expect(client.name, expected.count(), () -> refuse(client, "Nombre de joueurs refusé"));
		} else if (message instanceof ClientMessage.Start) {
			room.start(client.name, () -> refuse(client, "Impossible de lancer la partie"));
		} else if (message instanceof ClientMessage.Ready confirmation) {
			room.ready(client.name, confirmation.ready(), () -> refuse(client, "Confirmation refusée"));
		}
	}

	/** Une demande refusée : le joueur reste connecté. */
	private void refuse(Client client, String reason) {
		client.connection.send(new TextMessage(codec.encode(new ServerMessage.Rejected(reason))));
	}

	/** Une connexion refusée : le motif, puis la fermeture. */
	private void dismiss(Client client, String reason) {
		client.dismissed = true;
		refuse(client, reason);
		client.connection.close(CloseStatus.POLICY_VIOLATION);
	}

	/** Ce que le serveur sait d'un navigateur connecté. */
	private static final class Client {
		private final ClientConnection connection;
		private volatile String name;
		private volatile GameSession game;
		private volatile boolean dismissed;

		private Client(ClientConnection connection) {
			this.connection = connection;
		}
	}
}
