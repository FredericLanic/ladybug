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

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

import com.kycox.game.client.FrameBuffer;
import com.kycox.game.client.OnlineSession;
import com.kycox.game.client.SnapshotAssembler;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.input.InputSource;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.protocol.NoticeCode;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * La partie d'une session du serveur, vue de ce poste : les images du serveur passent par le
 * tampon de lecture, deviennent des photos que les vues dessinent comme celles d'un jeu local, et
 * les ordres de déplacement repartent vers le serveur.
 *
 * <p>Le serveur envoie une image à chaque battement, même dans la salle : la partie ne commence
 * pour ce poste qu'à la première image dont le statut n'est plus celui de la présentation, et se
 * termine au retour de ce statut. Tant que la question « quitter la partie ? » est posée, les photos
 * en portent le statut, pour que l'écran de la question s'affiche.
 *
 * <p>Tout se passe dans le fil de l'affichage.
 */
public class OnlineGame {
	private static final GameStatus ROOM_STATUS = GameStatus.PROGRAM_PRESENTATION;
	/** Délai avant de redire une direction tenue : le serveur l'oublie à chaque niveau. */
	private static final long REPEAT_MILLIS = 100;

	private final OnlineSession session;
	private final Consumer<GameSnapshot> publisher;
	private final GameMessaging messaging;
	private final LongSupplier clockMillis;
	private final FrameBuffer buffer = new FrameBuffer(this::release);
	private final SnapshotAssembler assembler = new SnapshotAssembler();
	private GameSnapshot shown;
	private boolean quitAsked;
	/** La dernière direction envoyée et son heure : une touche tenue ne la renvoie pas à chaque battement. */
	private MoveDirection lastDirection;
	private long lastDirectionSentAt;

	/**
	 * @param publisher   ce qui reçoit les photos de la partie pour les montrer
	 * @param messaging   où s'écrivent les avis du serveur (fantôme repris ou rendu)
	 * @param clockMillis l'heure en millisecondes ; un test donne la sienne
	 */
	public OnlineGame(OnlineSession session, Consumer<GameSnapshot> publisher, GameMessaging messaging,
	        LongSupplier clockMillis) {
		this.session = session;
		this.publisher = publisher;
		this.messaging = messaging;
		this.clockMillis = clockMillis;
	}

	/** Reçoit ce que le serveur vient d'envoyer : les images vont au tampon, les avis à l'écran. */
	public void receive(List<ServerMessage> messages) {
		messages.forEach(this::receive);
	}

	private void receive(ServerMessage message) {
		if (FrameBuffer.isPaced(message)) {
			buffer.push(message, clockMillis.getAsLong());
		} else if (message instanceof ServerMessage.Notice notice) {
			tell(notice.code());
		}
	}

	private void tell(NoticeCode code) {
		session.character().ifPresent(ghost -> {
			switch (code) {
			case GHOST_TAKEN_OVER -> messaging.addGhostTakenOver(ghost);
			case GHOST_RETURNED -> messaging.addGhostReturned(ghost);
			}
		});
	}

	/** Le temps passe : le tampon rend les images dont l'heure est venue. */
	public void beat() {
		buffer.tick(clockMillis.getAsLong());
	}

	private void release(ServerMessage message) {
		if (message instanceof ServerMessage.Layout layout) {
			assembler.layout(layout);
		} else if (message instanceof ServerMessage.Frame frame) {
			show(frame);
		}
	}

	private void show(ServerMessage.Frame frame) {
		if (frame.status() == ROOM_STATUS) {
			end();
			return;
		}
		assembler.snapshot(frame, session.character().orElse(null)).ifPresent(snapshot -> {
			shown = snapshot;
			publish();
		});
	}

	/** Le serveur est revenu à la salle : tout ce qui tenait à la partie est oublié. */
	private void end() {
		shown = null;
		quitAsked = false;
	}

	private void publish() {
		publisher.accept(quitAsked ? shown.withStatus(GameStatus.ASK_FORCE_END_GAME) : shown);
	}

	/** @return vrai de la première image de la partie jusqu'au retour à la salle */
	public boolean isPlaying() {
		return shown != null;
	}

	/** @return vrai tant que la question « quitter la partie ? » est posée */
	public boolean isQuitAsked() {
		return quitAsked;
	}

	/** Pose la question « quitter la partie ? » ; sans effet hors partie. */
	public void askToQuit() {
		changeQuestion(true);
	}

	/** Répond « non » : la partie reprend son écran. */
	public void continuePlaying() {
		changeQuestion(false);
	}

	private void changeQuestion(boolean asked) {
		if (isPlaying()) {
			quitAsked = asked;
			publish();
		}
	}

	/**
	 * Demande au serveur de tourner le personnage de ce poste. Un spectateur n'a pas de personnage, et
	 * une direction déjà demandée n'est redite qu'après {@value #REPEAT_MILLIS} ms.
	 */
	public void move(InputSource device, Position direction) {
		var requested = directionOf(direction);
		if (requested.isEmpty() || session.character().isEmpty() || isJustSent(requested.get())) {
			return;
		}
		lastDirection = requested.get();
		lastDirectionSentAt = clockMillis.getAsLong();
		session.move(lastDirection);
	}

	private boolean isJustSent(MoveDirection direction) {
		return direction == lastDirection && clockMillis.getAsLong() - lastDirectionSentAt < REPEAT_MILLIS;
	}

	private static Optional<MoveDirection> directionOf(Position direction) {
		if (GameMainConstants.POINT_UP.equals(direction)) {
			return Optional.of(MoveDirection.UP);
		}
		if (GameMainConstants.POINT_DOWN.equals(direction)) {
			return Optional.of(MoveDirection.DOWN);
		}
		if (GameMainConstants.POINT_LEFT.equals(direction)) {
			return Optional.of(MoveDirection.LEFT);
		}
		return GameMainConstants.POINT_RIGHT.equals(direction) ? Optional.of(MoveDirection.RIGHT) : Optional.empty();
	}
}
