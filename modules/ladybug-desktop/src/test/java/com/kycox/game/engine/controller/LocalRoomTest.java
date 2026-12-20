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

import static com.kycox.game.input.InputSource.KEYBOARD_ARROWS;
import static com.kycox.game.input.InputSource.KEYBOARD_ZQSD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.engine.model.Room;

/** La salle d'un poste : les appareils entrent, choisissent, règlent et lancent. */
class LocalRoomTest {
	private final Ladybug paprika = new Ladybug();
	private final LadybugsGroup ladybugs = new LadybugsGroup(List.of(new Ladybug(), paprika));
	private final GhostsGroup ghosts = mock(GhostsGroup.class);
	private final GameModel gameModel = mock(GameModel.class);
	private LocalRoom room;

	@BeforeEach
	void aRoomWithOneLadybugAndThreeGhosts() {
		paprika.setName("Paprika");
		ladybugs.setActiveCount(1);
		var three = List.of(ghost("Krok"), ghost("Fizz"), ghost("Blub"));
		when(ghosts.getGhosts()).thenReturn(three);
		when(gameModel.chooseLadybugCount(anyInt())).thenAnswer(call -> {
			int count = call.getArgument(0);
			if (count < 1 || count > ladybugs.capacity()) {
				return false;
			}
			ladybugs.setActiveCount(count);
			return true;
		});
		var players = new ConnectedPlayers(ghosts, ladybugs, mock(PlayerInputs.class));
		room = new LocalRoom(players, gameModel, ladybugs, ghosts);
	}

	private static Ghost ghost(String name) {
		var ghost = mock(Ghost.class);
		when(ghost.getName()).thenReturn(name);
		return ghost;
	}

	private List<String> characters() {
		return room.members().stream().map(Room.Member::character).toList();
	}

	@Test
	@DisplayName("chaque appareil qui entre reçoit un personnage, déjà confirmé")
	void joiningDevicesAreSeatedAndReady() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		assertThat(characters()).containsExactly("Ladybug", "Krok");
		assertThat(room.members()).allMatch(Room.Member::ready);
		assertThat(room.characters()).containsExactly("Ladybug", "Krok", "Fizz", "Blub");
	}

	@Test
	@DisplayName("changer de personnage saute ceux qui sont pris")
	void changingCharacterSkipsTakenOnes() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		room.changeCharacter(KEYBOARD_ZQSD, 1);
		assertThat(characters()).containsExactly("Ladybug", "Fizz");

		room.changeCharacter(KEYBOARD_ARROWS, 1);
		assertThat(characters()).containsExactly("Krok", "Fizz");
	}

	@Test
	@DisplayName("après le dernier personnage, on se retire, puis on peut revenir")
	void afterTheLastCharacterTheDeviceWithdraws() {
		room.join(KEYBOARD_ARROWS);

		room.changeCharacter(KEYBOARD_ARROWS, -1);
		assertThat(room.members()).isEmpty();

		room.changeCharacter(KEYBOARD_ARROWS, 1);
		assertThat(room.members()).isEmpty();

		room.join(KEYBOARD_ARROWS);
		assertThat(characters()).containsExactly("Ladybug");
	}

	@Test
	@DisplayName("partir libère la place")
	void leavingFreesTheCharacter() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		room.leave(KEYBOARD_ARROWS);
		room.changeCharacter(KEYBOARD_ZQSD, -1);

		assertThat(characters()).containsExactly("Ladybug");
	}

	@Test
	@DisplayName("seul le premier arrivé règle le nombre de Ladybug")
	void onlyTheFirstDeviceChangesTheLadybugCount() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		room.changeLadybugCount(KEYBOARD_ZQSD, 1);
		assertThat(ladybugs.getLadybugs()).hasSize(1);

		room.changeLadybugCount(KEYBOARD_ARROWS, 1);
		assertThat(ladybugs.getLadybugs()).hasSize(2);
		assertThat(room.characters()).startsWith("Ladybug", "Paprika");

		room.changeLadybugCount(KEYBOARD_ARROWS, 1);
		assertThat(ladybugs.getLadybugs()).hasSize(2);
		assertThat(room.members()).allMatch(Room.Member::ready);
	}

	@Test
	@DisplayName("le premier arrivé lance : chaque appareil pilote son personnage")
	void theFirstDeviceLaunchesTheGame() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		room.launch(KEYBOARD_ZQSD);
		verify(gameModel, never()).startLocalGame(any());

		room.launch(KEYBOARD_ARROWS);
		verify(gameModel).startLocalGame(Map.of(KEYBOARD_ARROWS, "Ladybug", KEYBOARD_ZQSD, "Krok"));
	}

	@Test
	@DisplayName("après la partie, la salle se rouvre avec les mêmes appareils")
	void theRoomReopensAfterTheGame() {
		room.join(KEYBOARD_ARROWS);
		room.launch(KEYBOARD_ARROWS);

		room.onBeat();
		room.changeLadybugCount(KEYBOARD_ARROWS, 1);
		assertThat(ladybugs.getLadybugs()).hasSize(1);

		when(gameModel.isProgramPresentation()).thenReturn(true);
		room.onBeat();
		room.changeLadybugCount(KEYBOARD_ARROWS, 1);

		assertThat(ladybugs.getLadybugs()).hasSize(2);
		assertThat(characters()).containsExactly("Ladybug");
		assertThat(room.members()).allMatch(Room.Member::ready);
	}
}
