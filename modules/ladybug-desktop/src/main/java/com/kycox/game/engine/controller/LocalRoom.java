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
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.context.event.EventListener;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.Room;
import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;

/**
 * La salle d'un poste : chaque appareil (groupe de touches ou manette) en est un
 * membre. Elle traduit leurs demandes pour la {@link Room}, qui porte les règles,
 * et lance la partie. Sur un poste, personne n'a à se déclarer « prêt » : chaque
 * choix est confirmé aussitôt.
 */
@GuiComponent
public class LocalRoom {
	private final ConnectedPlayers players;
	private final GameModel gameModel;
	private final LadybugsGroup ladybugs;
	private final Room room;

	public LocalRoom(ConnectedPlayers players, GameModel gameModel, LadybugsGroup ladybugs, GhostsGroup ghostsGroup) {
		this.players = players;
		this.gameModel = gameModel;
		this.ladybugs = ladybugs;
		this.room = new Room(players, ladybugs, () -> ghostsGroup.getGhosts().stream().map(Ghost::getName).toList(),
		        1 + players.maxHumanGhosts());
	}

	/** L'appareil entre et reçoit un personnage libre. */
	public void join(InputSource device) {
		room.join(idOf(device));
		confirmChoices();
	}

	/** L'appareil quitte la salle et libère son personnage. */
	public void leave(InputSource device) {
		room.leave(idOf(device));
		confirmChoices();
	}

	/**
	 * L'appareil passe au personnage libre suivant ou précédent. Entre le dernier
	 * et le premier se trouve « je me retire » : il quitte alors la salle.
	 *
	 * @param step {@code 1} pour le suivant, {@code -1} pour le précédent
	 */
	public void changeCharacter(InputSource device, int step) {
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
	public void changeLadybugCount(InputSource device, int step) {
		if (room.canSetUp(idOf(device)) && gameModel.chooseLadybugCount(ladybugs.getLadybugs().size() + step)) {
			room.adaptToLadybugCount();
			confirmChoices();
		}
	}

	/** L'organisateur lance la partie, si un appareil tient un Ladybug. */
	public void launch(InputSource device) {
		if (!room.canLaunch(idOf(device))) {
			return;
		}
		room.launch();
		gameModel.startLocalGame(charactersByDevice());
	}

	/** La partie finie, la salle se rouvre avec les mêmes appareils. */
	@EventListener(EventGameModel.class)
	public void onBeat() {
		if (room.isInGame() && gameModel.isProgramPresentation()) {
			room.endGame();
			confirmChoices();
		}
	}

	/** Les membres, dans l'ordre d'arrivée. */
	public List<Room.Member> members() {
		return room.members();
	}

	/** Les personnages de la partie : les Ladybug en jeu, puis les fantômes. */
	public List<String> characters() {
		return room.characters();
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
