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

import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kycox.game.engine.controller.WaitingRoom;
import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;

/**
 * Ce que demandent les navigateurs : le bonjour, les ordres de jeu, la salle et le passage d'une partie à
 * l'autre. Tourne sur les fils du réseau : le jeu n'est touché que par sa boucle.
 */
final class ClientRequests {
	private static final Logger logger = LoggerFactory.getLogger(ClientRequests.class);

	private final GameRegistry games;
	private final int unknownCodeLimit;
	private final AtomicInteger playerNumber = new AtomicInteger();

	ClientRequests(GameRegistry games, int unknownCodeLimit) {
		this.games = games;
		this.unknownCodeLimit = unknownCodeLimit;
	}

	/** Sans {@code default} : un message ajouté au protocole et oublié ici ne compile pas. */
	void serve(ConnectedClient client, ClientMessage message) {
		if (!(message instanceof ClientMessage.Hello) && !client.isGreeted()) {
			client.dismiss(RejectionReason.HELLO_EXPECTED);
			return;
		}
		switch (message) {
		case ClientMessage.Hello hello -> greet(client, hello);
		case ClientMessage.Move move -> client.game().controller().move(client.name(), move.direction());
		case ClientMessage.ChooseCharacter choice -> room(client).choose(client.name(), choice.character(),
		        client.refusal(RejectionReason.CHARACTER_UNAVAILABLE));
		case ClientMessage.ExpectPlayers expected -> room(client).expect(client.name(), expected.count(),
		        client.refusal(RejectionReason.PLAYER_COUNT_REFUSED));
		case ClientMessage.SetLadybugCount count -> room(client).setLadybugCount(client.name(), count.count(),
		        client.refusal(RejectionReason.LADYBUG_COUNT_REFUSED));
		case ClientMessage.Start start -> room(client).start(client.name(),
		        client.refusal(RejectionReason.START_IMPOSSIBLE));
		case ClientMessage.Ready confirmation -> room(client).ready(client.name(), confirmation.ready(),
		        client.refusal(RejectionReason.CONFIRMATION_REFUSED));
		case ClientMessage.PlaySolo solo -> playSolo(client, solo.settings());
		case ClientMessage.CreateSession request -> createSession(client, request);
		case ClientMessage.JoinSession request -> joinSession(client, request.code());
		case ClientMessage.Leave leave -> move(client, games.sharedFrom(client.game()));
		case ClientMessage.ChangeSettings change -> changeSessionSettings(client, change.settings());
		}
	}

	/** La connexion est fermée : la place du joueur se libère. */
	void disconnect(ConnectedClient client) {
		var game = client.game();
		if (game == null) {
			return;
		}
		leave(client, game);
		games.quit(game);
	}

	private static WaitingRoom room(ConnectedClient client) {
		return client.game().room();
	}

	private static void leave(ConnectedClient client, GameSession game) {
		game.gameLoop().submit(() -> game.clients().leave(client.connection()));
		game.room().leave(client.name());
	}

	private void greet(ConnectedClient client, ClientMessage.Hello hello) {
		if (client.isGreeted()) {
			client.dismiss(RejectionReason.HELLO_ALREADY_RECEIVED);
		} else if (hello.protocolVersion() != Protocol.VERSION) {
			client.dismiss(RejectionReason.OUTDATED_PAGE);
		} else {
			client.nameAs("joueur-" + playerNumber.incrementAndGet());
			welcome(client, games.shared());
		}
	}

	/**
	 * Le navigateur entre dans cette partie : accueil, labyrinthe, puis la salle.
	 * La partie commune se regarde seulement : sans entrer dans sa salle, il n'y
	 * obtient ni personnage ni rôle d'organisateur.
	 */
	private void welcome(ConnectedClient client, GameSession game) {
		client.enter(game);
		var welcome = new ServerMessage.Welcome(Protocol.VERSION, client.name());
		game.gameLoop().submit(() -> game.clients().join(client.connection(), welcome));
		if (!games.isShared(game)) {
			game.room().join(client.name());
		}
	}

	/** Le navigateur quitte sa partie pour celle-ci, sans couper la liaison. */
	private void move(ConnectedClient client, GameSession target) {
		var old = client.game();
		if (old == target) {
			return;
		}
		leave(client, old);
		welcome(client, target);
	}

	/** Une partie privée où le joueur est Ladybug, lancée aussitôt. */
	private void playSolo(ConnectedClient client, GameSettings settings) {
		games.openFrom(client.game()).ifPresentOrElse(game -> {
			move(client, game);
			var room = game.room();
			changeSoloSettings(client, settings);
			room.setLadybugCount(client.name(), 1, client.refusal(RejectionReason.LADYBUG_COUNT_REFUSED));
			room.expect(client.name(), 1, client.refusal(RejectionReason.PLAYER_COUNT_REFUSED));
			room.ready(client.name(), true, client.refusal(RejectionReason.CONFIRMATION_REFUSED));
			room.start(client.name(), client.refusal(RejectionReason.START_IMPOSSIBLE));
		}, client.refusal(RejectionReason.SERVER_FULL));
	}

	/** Une session à plusieurs, dont le navigateur est l'organisateur. */
	private void createSession(ConnectedClient client, ClientMessage.CreateSession request) {
		games.openFrom(client.game()).ifPresentOrElse(game -> {
			move(client, game);
			changeSessionSettings(client, request.settings());
			game.room().expect(client.name(), request.expectedPlayers(),
			        client.refusal(RejectionReason.PLAYER_COUNT_REFUSED));
			var created = new ServerMessage.SessionCreated(games.codeOf(game));
			// après l'accueil, qui passe lui aussi par la boucle de la partie
			game.gameLoop().submit(() -> client.send(created));
		}, client.refusal(RejectionReason.SERVER_FULL));
	}

	private void joinSession(ConnectedClient client, String code) {
		games.joinFrom(client.game(), code).ifPresentOrElse(game -> move(client, game), () -> unknownCode(client));
	}

	private void changeSoloSettings(ConnectedClient client, GameSettings settings) {
		room(client).settings(client.name(), settings.litLamp(), settings.startLevel(), true,
		        client.refusal(RejectionReason.SETTINGS_REFUSED));
	}

	private void changeSessionSettings(ConnectedClient client, GameSettings settings) {
		room(client).settings(client.name(), settings.litLamp(), settings.startLevel(), false,
		        client.refusal(RejectionReason.SETTINGS_REFUSED));
	}

	/** Un code de session inconnu : refusé, et coupé s'il en essaie trop (devinettes). */
	private void unknownCode(ConnectedClient client) {
		client.refuse(RejectionReason.UNKNOWN_SESSION);
		if (client.countUnknownCode() > unknownCodeLimit) {
			logger.warn("A client tries too many session codes, disconnecting");
			client.shutOut();
		}
	}
}
