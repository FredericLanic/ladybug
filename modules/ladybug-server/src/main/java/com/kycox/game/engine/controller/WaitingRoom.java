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
package com.kycox.game.engine.controller;

import static com.kycox.game.tools.GameMainConstants.PACE;

import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.GhostTakeoverWatch;
import com.kycox.game.engine.model.Room;
import com.kycox.game.protocol.NoticeCode;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.tools.timer.TickCountdown;

import org.springframework.context.event.EventListener;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * La salle d'attente (étapes W6a et W6b), une par partie du serveur. Les règles
 * sont dans {@link Room} ; ici, les demandes des comptes, le décompte, les appels
 * à la partie et les messages aux joueurs.
 *
 * <p>Le niveau se charge dès le lancement ; le décompte s'affiche dessus pendant
 * la musique de début et finit quand les personnages peuvent bouger. Il ne
 * s'annule pas.
 *
 * <p>Comme le {@link NetworkController}, ses demandes arrivent sur les fils du
 * réseau et sont exécutées sur le fil du jeu par la {@link GameLoop}.
 */
public class WaitingRoom {
	private static final int BEATS_PER_SECOND = 1000 / PACE;

	private final GameLoop gameLoop;
	private final ConnectedPlayers players;
	private final GameModel gameModel;
	private final LadybugsGroup ladybugs;
	private final Room room;
	private final Consumer<ServerMessage> publisher;
	/** Envoie un message au seul joueur qui tient ce personnage. */
	private final BiConsumer<String, ServerMessage> toCharacter;
	/** Les battements entre le lancement et le premier mouvement. */
	private final int startingBeats;
	/** Repère les fantômes repris par l'ordinateur ou rendus à leur joueur. */
	private final GhostTakeoverWatch ghostTakeovers;
	private int countdownBeats;

	/**
	 * @param ladybugs   les Ladybug connus ; ceux qui sont en jeu sont des personnages à choisir
	 * @param ghostNames les fantômes de la partie
	 * @param maxPlayers un Ladybug et les fantômes jouables par des humains : chaque
	 *                   Ladybug de plus en jeu ajoute une place
	 * @param publisher  envoie l'état de la salle à tous les navigateurs
	 * @param toCharacter envoie un message au joueur qui tient ce personnage, et à lui seul
	 * @param startingMilliseconds la durée du début de niveau, musique comprise
	 */
	public WaitingRoom(GameLoop gameLoop, ConnectedPlayers players, GameModel gameModel, LadybugsGroup ladybugs,
	        Supplier<List<String>> ghostNames, int maxPlayers, Consumer<ServerMessage> publisher,
	        BiConsumer<String, ServerMessage> toCharacter, long startingMilliseconds) {
		this.gameLoop = gameLoop;
		this.players = players;
		this.gameModel = gameModel;
		this.ladybugs = ladybugs;
		this.room = new Room(players, ladybugs, ghostNames, maxPlayers);
		this.publisher = publisher;
		this.toCharacter = toCharacter;
		this.ghostTakeovers = new GhostTakeoverWatch(players::isGhostTakenOver);
		// un battement de plus : celui qui charge le niveau, avant que la durée ne coure
		this.startingBeats = TickCountdown.ticksFor(startingMilliseconds) + 1;
	}

	/** Le compte entre dans la salle ; hors partie, il reçoit un personnage libre. */
	public void join(String account) {
		gameLoop.submit(() -> {
			room.join(account);
			publish();
		});
	}

	/**
	 * Le compte s'est déconnecté : son personnage est libéré. Rien ne change pour
	 * un compte qui n'est pas entré (celui qui regarde la partie commune).
	 */
	public void leave(String account) {
		gameLoop.submit(() -> {
			if (!room.leave(account)) {
				return;
			}
			if (room.mustStop()) {
				gameModel.forceStopGame();
			}
			publish();
		});
	}

	/**
	 * Le compte prend un personnage ({@code null} : il regarde).
	 *
	 * @param onRefused appelé, sur le fil du jeu, si la salle refuse (voir
	 *                  {@link Room#choose})
	 */
	public void choose(String account, String character, Runnable onRefused) {
		gameLoop.submit(() -> answer(room.choose(account, character), onRefused));
	}

	/**
	 * Le joueur confirme son personnage, ou retire sa confirmation.
	 *
	 * @param onRefused appelé, sur le fil du jeu, pendant une partie ou si le
	 *                  compte n'a pas de personnage
	 */
	public void ready(String account, boolean ready, Runnable onRefused) {
		gameLoop.submit(() -> answer(room.ready(account, ready), onRefused));
	}

	/**
	 * Le nombre de joueurs attendus.
	 *
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, ou si le nombre est impossible
	 */
	public void expect(String account, int count, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (!room.expect(account, count)) {
				onRefused.run();
				return;
			}
			publish();
		});
	}

	/**
	 * Le nombre de Ladybug de la partie, de 1 à 4. Ceux qui tenaient un Ladybug
	 * devenu inutile le rendent ; en solo, il reste bleu.
	 *
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, ou si le nombre est impossible
	 */
	public void setLadybugCount(String account, int count, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (!room.canSetUp(account) || !gameModel.chooseLadybugCount(count)) {
				onRefused.run();
				return;
			}
			room.adaptToLadybugCount();
			publish();
		});
	}

	/**
	 * Les réglages de la partie.
	 *
	 * @param solo      vrai pour une partie solo, qui règle sa lampe elle-même
	 * @param onRefused appelé si le compte n'est pas l'organisateur, pendant une
	 *                  partie, ou si le niveau n'existe pas
	 */
	public void settings(String account, boolean litLamp, int startLevel, boolean solo, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (!room.canSetUp(account) || !gameModel.chooseSettings(litLamp, startLevel, solo)) {
				onRefused.run();
			}
		});
	}

	/**
	 * Lancer la partie : accepté de l'organisateur, depuis l'écran de
	 * présentation, si quelqu'un tient Ladybug et que tous les joueurs sont prêts.
	 *
	 * @param onRefused appelé, sur le fil du jeu, sinon
	 */
	public void start(String account, Runnable onRefused) {
		gameLoop.submit(() -> {
			if (!room.canLaunch(account) || !gameModel.isProgramPresentation()) {
				onRefused.run();
				return;
			}
			launch();
		});
	}

	/** À chaque battement : le décompte, et le retour dans la salle après la partie. */
	@EventListener(EventGameModel.class)
	public void onBeat() {
		if (!room.isInGame()) {
			return;
		}
		if (gameModel.isProgramPresentation()) {
			countdownBeats = 0;
			ghostTakeovers.reset();
			room.endGame();
			publish();
		} else if (countdownBeats > 0) {
			countdownBeats--;
			if (countdownBeats % BEATS_PER_SECOND == 0) {
				publish();
			}
		} else {
			tellGhostsTakenOverOrReturned();
		}
	}

	/**
	 * Pendant la partie, le joueur dont le fantôme n'a plus de vie, ou en a regagné
	 * une, en est prévenu une seule fois, et lui seul.
	 */
	private void tellGhostsTakenOverOrReturned() {
		ghostTakeovers.changes(room.heldGhosts()).forEach(change -> toCharacter.accept(change.ghost(),
		        new ServerMessage.Notice(noticeFor(change.kind()))));
	}

	private static NoticeCode noticeFor(GhostTakeoverWatch.Kind kind) {
		return switch (kind) {
		case TAKEN_OVER -> NoticeCode.GHOST_TAKEN_OVER;
		case RETURNED -> NoticeCode.GHOST_RETURNED;
		};
	}

	private void launch() {
		room.launch();
		countdownBeats = startingBeats;
		publish();
		gameModel.startWithHumanGhosts(players.humanGhosts());
	}

	/** La salle n'est publiée que si la demande a changé quelque chose. */
	private void answer(Room.Result result, Runnable onRefused) {
		switch (result) {
		case REFUSED -> onRefused.run();
		case CHANGED -> publish();
		case UNCHANGED -> {
			// rien de neuf à montrer
		}
		}
	}

	private void publish() {
		var list = room.members().stream().map(
		        member -> new ServerMessage.Player(member.id(), member.character(), member.ready(), member.organizer()))
		        .toList();
		var countdown = (countdownBeats + BEATS_PER_SECOND - 1) / BEATS_PER_SECOND;
		publisher.accept(new ServerMessage.LobbyState(list, room.characters(), room.canStart(), room.expectedPlayers(),
		        room.maxPlayers(), countdown, ladybugSeats()));
	}

	private List<ServerMessage.LadybugSeat> ladybugSeats() {
		return ladybugs.getLadybugs().stream()
		        .map(ladybug -> new ServerMessage.LadybugSeat(ladybug.getName(), ladybug.getColor())).toList();
	}
}
