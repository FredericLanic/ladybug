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
import java.util.stream.Stream;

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
 * La salle d'un poste : chaque appareil (groupe de touches ou manette) y tient une
 * place. Elle traduit leurs demandes pour la {@link Room}, qui porte les règles,
 * et lance la partie. Sur un poste, personne n'a à se déclarer « prêt » : chaque
 * choix est confirmé aussitôt.
 */
@GuiComponent
public class LocalRoom implements RoomControls {

	/** Une place, telle qu'on la montre ; {@code character} est {@code null} s'il attend. */
	public record Seat(InputSource device, String character, boolean organizer) {
	}

	private final ConnectedPlayers players;
	private final GameModel gameModel;
	private final LadybugsGroup ladybugs;
	private final Room room;
	private final DeviceSeats devices = new DeviceSeats();
	private final ConnectedPads pads;
	private final GameMessaging gameMessaging;
	/** Les fantômes que l'ordinateur vient de reprendre ou de rendre, à annoncer. */
	private final GhostTakeoverWatch ghostTakeovers;

	public LocalRoom(ConnectedPlayers players, GameModel gameModel, LadybugsGroup ladybugs, GhostsGroup ghostsGroup,
	        GameMessaging gameMessaging, ConnectedPads pads) {
		this.pads = pads;
		this.players = players;
		this.gameModel = gameModel;
		this.ladybugs = ladybugs;
		this.room = new Room(players, ladybugs, () -> ghostsGroup.getGhosts().stream().map(Ghost::getName).toList(),
		        1 + players.maxHumanGhosts());
		this.gameMessaging = gameMessaging;
		this.ghostTakeovers = new GhostTakeoverWatch(players::isGhostTakenOver);
	}

	/** Ouvre la salle, avec les appareils de la fois précédente ; la première fois, avec les flèches. */
	public void reopen() {
		if (room.members().isEmpty()) {
			join(InputSource.KEYBOARD_ARROWS);
		}
		room.adaptToLadybugCount();
		confirmChoices();
	}

	/** L'appareil entre et reçoit un personnage libre ; sans effet s'il est déjà là. */
	@Override
	public void join(InputSource device) {
		room.join(devices.open(device));
		confirmChoices();
	}

	/** L'appareil quitte la salle et libère son personnage. */
	@Override
	public void leave(InputSource device) {
		devices.close(device).ifPresent(room::leave);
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
		freeDevices().filter(InputSource::isKeyboard).findFirst().ifPresent(this::join);
	}

	/** Le premier appareil libre entre : un groupe de touches, sinon une manette branchée. */
	public void addPlayer() {
		if (canAddPlayer()) {
			freeDevices().findFirst().ifPresent(this::join);
		}
	}

	/** La touche « − » : le dernier arrivé quitte la salle, où il reste toujours quelqu'un. */
	@Override
	public void removeLastPlayer() {
		if (canRemovePlayer()) {
			leave(seats().getLast().device());
		}
	}

	/** Le personnage libre suivant ou précédent pour la place de cet appareil. */
	public void selectCharacter(InputSource device, int step) {
		var characters = room.characters();
		// sans personnage, le premier essai tombe sur le premier de la liste
		var current = players.characterOf(seatOf(device)).map(characters::indexOf).orElse(-step);
		for (var tries = 1; tries < characters.size(); tries++) {
			var index = Math.floorMod(current + step * tries, characters.size());
			if (room.choose(seatOf(device), characters.get(index)) == Room.Result.CHANGED) {
				confirmChoices();
				return;
			}
		}
	}

	/** La place passe à la commande suivante ou précédente ; une commande déjà prise s'échange. */
	public void selectDevice(InputSource device, int step) {
		var choices = Arrays.stream(InputSource.values()).filter(other -> other == device || isUsable(other)).toList();
		var next = choices.get(Math.floorMod(choices.indexOf(device) + step, choices.size()));
		if (next != device) {
			devices.exchange(device, next);
		}
	}

	private boolean isUsable(InputSource device) {
		return device.isKeyboard() || pads.devices().contains(device);
	}

	private Stream<InputSource> freeDevices() {
		return Arrays.stream(InputSource.values()).filter(this::isUsable).filter(device -> !contains(device));
	}

	/** Un Ladybug de plus ou de moins, demandé à la souris ; sans effet hors des limites. */
	public void changeLadybugCount(int step) {
		if (gameModel.chooseLadybugCount(ladybugCount() + step)) {
			room.adaptToLadybugCount();
			confirmChoices();
		}
	}

	/** Vrai tant qu'il reste une place et une commande libre. */
	public boolean canAddPlayer() {
		return room.members().size() < room.maxPlayers() && freeDevices().findAny().isPresent();
	}

	public boolean canRemovePlayer() {
		return room.members().size() > 1;
	}

	public boolean canAddLadybug() {
		return ladybugCount() < ladybugs.capacity();
	}

	/** Un Ladybug de moins, c'est une place de moins : personne ne doit rester sans personnage. */
	public boolean canRemoveLadybug() {
		return ladybugCount() > 1 && room.members().size() < room.maxPlayers();
	}

	@Override
	public boolean contains(InputSource device) {
		return devices.seatOf(device).isPresent();
	}

	/** Les places, dans l'ordre d'arrivée. */
	public List<Seat> seats() {
		return room.members().stream().map(
		        member -> new Seat(devices.deviceOf(member.id()), member.character(), member.organizer()))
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
		var current = players.characterOf(seatOf(device)).map(characters::indexOf).orElse(withdrawal);
		for (var tries = 1; tries < slots; tries++) {
			var index = Math.floorMod(current + step * tries, slots);
			if (index == withdrawal) {
				leave(device);
				return;
			}
			if (room.choose(seatOf(device), characters.get(index)) == Room.Result.CHANGED) {
				confirmChoices();
				return;
			}
		}
	}

	/** L'organisateur, premier arrivé, ajoute ou retire un Ladybug. */
	private void changeLadybugCount(InputSource device, int step) {
		if (room.canSetUp(seatOf(device))) {
			changeLadybugCount(step);
		}
	}

	/** Le bouton « Jouer » : la partie commence avec tous les personnages de la salle. */
	public void launch() {
		if (canLaunch()) {
			startGame();
		}
	}

	/** L'organisateur lance la partie. */
	private void launch(InputSource device) {
		if (room.canLaunch(seatOf(device))) {
			startGame();
		}
	}

	private void startGame() {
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
		        .collect(Collectors.toMap(member -> devices.deviceOf(member.id()), Room.Member::character));
	}

	/** @param device un appareil présent dans la salle */
	private String seatOf(InputSource device) {
		return devices.seatOf(device).orElseThrow();
	}
}
