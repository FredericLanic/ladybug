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

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.context.event.EventListener;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.GhostTakeoverWatch;
import com.kycox.game.engine.model.Room;
import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.MenuCommand;

/**
 * La salle d'un poste : chaque appareil (groupe de touches ou manette) en est un
 * membre. Elle traduit leurs demandes pour la {@link Room}, qui porte les règles,
 * et lance la partie. Sur un poste, personne n'a à se déclarer « prêt » : chaque
 * choix est confirmé aussitôt.
 */
@GuiComponent
public class LocalRoom implements RoomControls {

	/** Une place, telle qu'on la montre ; {@code character} est {@code null} s'il attend. */
	public record Seat(InputSource device, String character, boolean organizer) {
	}

	/** Les boutons « + » et « − » de la salle. */
	public enum RosterButton {
		ADD, REMOVE
	}

	/** Durée pendant laquelle un bouton reste allumé, en battements. */
	static final int LIT_BEATS = 5;

	private RosterButton pressedButton;
	private int litBeats;
	private final ConnectedPlayers players;
	private final GameModel gameModel;
	private final LadybugsGroup ladybugs;
	private final Room room;
	private final GameMessaging gameMessaging;
	/** Les fantômes que l'ordinateur vient de reprendre ou de rendre, à annoncer. */
	private final GhostTakeoverWatch ghostTakeovers;

	public LocalRoom(ConnectedPlayers players, GameModel gameModel, LadybugsGroup ladybugs, GhostsGroup ghostsGroup,
	        GameMessaging gameMessaging) {
		this.players = players;
		this.gameModel = gameModel;
		this.ladybugs = ladybugs;
		this.room = new Room(players, ladybugs, () -> ghostsGroup.getGhosts().stream().map(Ghost::getName).toList(),
		        1 + players.maxHumanGhosts());
		this.gameMessaging = gameMessaging;
		this.ghostTakeovers = new GhostTakeoverWatch(players::isGhostTakenOver);
	}

	/** Ouvre la salle, avec les appareils de la fois précédente. */
	public void reopen() {
		room.adaptToLadybugCount();
		confirmChoices();
	}

	/** L'appareil entre et reçoit un personnage libre ; sans effet s'il est déjà là. */
	@Override
	public void join(InputSource device) {
		room.join(idOf(device));
		confirmChoices();
	}

	/** L'appareil quitte la salle et libère son personnage. */
	@Override
	public void leave(InputSource device) {
		room.leave(idOf(device));
		confirmChoices();
	}

	/**
	 * Une commande d'un appareil. La première le fait entrer, sauf « retour » qui
	 * ramène alors au menu. Ensuite : gauche et droite changent de personnage, haut
	 * et bas le nombre de Ladybug, « valider » lance la partie et « retour » le
	 * retire de la salle.
	 */
	@Override
	public void apply(InputSource device, MenuCommand command) {
		if (!contains(device)) {
			enterOrGoBack(device, command);
			return;
		}
		switch (command) {
		case LEFT -> changeCharacter(device, -1);
		case RIGHT -> changeCharacter(device, 1);
		case UP -> changeLadybugCount(device, 1);
		case DOWN -> changeLadybugCount(device, -1);
		case CONFIRM -> launch(device);
		case BACK -> leave(device);
		}
	}

	/** La touche Entrée : le clavier entier sert l'organisateur, s'il joue au clavier. */
	@Override
	public void launchFromKeyboard() {
		seats().stream().filter(Seat::organizer).map(Seat::device).filter(InputSource::isKeyboard).findFirst()
		        .ifPresent(this::launch);
	}

	/** La touche « + » : le premier groupe de touches absent entre dans la salle. */
	@Override
	public void addKeyboardPlayer() {
		absentKeyboard().ifPresent(device -> {
			join(device);
			light(RosterButton.ADD);
		});
	}

	/** La touche « − » : le dernier arrivé quitte la salle. */
	@Override
	public void removeLastPlayer() {
		var seats = seats();
		if (!seats.isEmpty()) {
			leave(seats.getLast().device());
			light(RosterButton.REMOVE);
		}
	}

	/** Faux quand le bouton n'aurait rien à faire. */
	public boolean isUseful(RosterButton button) {
		return switch (button) {
		case ADD -> absentKeyboard().isPresent();
		case REMOVE -> !room.members().isEmpty();
		};
	}

	/** Vrai juste après un appui sur ce bouton. */
	public boolean isLit(RosterButton button) {
		return litBeats > 0 && button == pressedButton;
	}

	private Optional<InputSource> absentKeyboard() {
		return Arrays.stream(InputSource.values()).filter(InputSource::isKeyboard).filter(device -> !contains(device))
		        .findFirst();
	}

	private void light(RosterButton button) {
		pressedButton = button;
		litBeats = LIT_BEATS;
	}

	@Override
	public boolean contains(InputSource device) {
		return room.members().stream().anyMatch(member -> member.id().equals(idOf(device)));
	}

	/** Les places, dans l'ordre d'arrivée. */
	public List<Seat> seats() {
		return room.members().stream().map(
		        member -> new Seat(InputSource.valueOf(member.id()), member.character(), member.organizer()))
		        .toList();
	}

	public int ladybugCount() {
		return ladybugs.getLadybugs().size();
	}

	/** Vrai quand l'organisateur peut lancer la partie. */
	public boolean canLaunch() {
		return room.canStart();
	}

	/**
	 * En partie, annonce les fantômes repris ou rendus. La partie finie, la salle
	 * est prête à resservir avec les mêmes appareils.
	 */
	@EventListener(EventGameModel.class)
	public void onBeat() {
		litBeats = Math.max(0, litBeats - 1);
		if (!room.isInGame()) {
			return;
		}
		if (gameModel.isProgramPresentation()) {
			closeGame();
		} else {
			announceGhostTakeovers();
		}
	}

	private void closeGame() {
		ghostTakeovers.reset();
		room.endGame();
		confirmChoices();
	}

	/** Tout le monde lit le même écran : le message nomme le fantôme. */
	private void announceGhostTakeovers() {
		ghostTakeovers.changes(room.heldGhosts()).forEach(change -> {
			switch (change.kind()) {
			case TAKEN_OVER -> gameMessaging.addGhostTakenOver(change.ghost());
			case RETURNED -> gameMessaging.addGhostReturned(change.ghost());
			}
		});
	}

	private void enterOrGoBack(InputSource device, MenuCommand command) {
		if (command == MenuCommand.BACK) {
			gameModel.leaveLobby();
		} else {
			join(device);
		}
	}

	/**
	 * L'appareil passe au personnage libre suivant ou précédent. Entre le dernier
	 * et le premier se trouve « je me retire » : il quitte alors la salle.
	 */
	private void changeCharacter(InputSource device, int step) {
		var characters = room.characters();
		var withdrawal = characters.size();
		var slots = withdrawal + 1;
		var current = players.characterOf(idOf(device)).map(characters::indexOf).orElse(withdrawal);
		for (var tries = 1; tries < slots; tries++) {
			var index = Math.floorMod(current + step * tries, slots);
			if (index == withdrawal) {
				leave(device);
				return;
			}
			if (room.choose(idOf(device), characters.get(index)) == Room.Result.CHANGED) {
				confirmChoices();
				return;
			}
		}
	}

	/** L'organisateur, premier arrivé, ajoute ou retire un Ladybug. */
	private void changeLadybugCount(InputSource device, int step) {
		if (room.canSetUp(idOf(device)) && gameModel.chooseLadybugCount(ladybugCount() + step)) {
			room.adaptToLadybugCount();
			confirmChoices();
		}
	}

	/** L'organisateur lance la partie, si un appareil tient un Ladybug. */
	private void launch(InputSource device) {
		if (!room.canLaunch(idOf(device))) {
			return;
		}
		room.launch();
		gameModel.startLocalGame(charactersByDevice());
	}

	/** Les places changent à chaque demande : ceux qui en ont une la confirment. */
	private void confirmChoices() {
		room.members().stream().filter(member -> member.character() != null)
		        .forEach(member -> room.ready(member.id(), true));
	}

	private Map<InputSource, String> charactersByDevice() {
		return room.members().stream().filter(member -> member.character() != null)
		        .collect(Collectors.toMap(member -> InputSource.valueOf(member.id()), Room.Member::character));
	}

	private static String idOf(InputSource device) {
		return device.name();
	}
}
