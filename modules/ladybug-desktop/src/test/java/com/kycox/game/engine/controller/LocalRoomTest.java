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

import static com.kycox.game.input.InputSource.XBOX_PAD_2;
import static com.kycox.game.input.InputSource.KEYBOARD_ARROWS;
import static com.kycox.game.input.InputSource.KEYBOARD_IJKL;
import static com.kycox.game.input.InputSource.XBOX_PAD_1;
import static com.kycox.game.input.InputSource.KEYBOARD_ZQSD;
import static com.kycox.game.menu.MenuCommand.BACK;
import static com.kycox.game.menu.MenuCommand.CONFIRM;
import static com.kycox.game.menu.MenuCommand.DOWN;
import static com.kycox.game.menu.MenuCommand.LEFT;
import static com.kycox.game.menu.MenuCommand.RIGHT;
import static com.kycox.game.menu.MenuCommand.UP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;

/** La salle d'un poste : les appareils entrent, choisissent, règlent et lancent. */
class LocalRoomTest {
	private final Ladybug paprika = new Ladybug();
	private final LadybugsGroup ladybugs = new LadybugsGroup(List.of(new Ladybug(), paprika));
	private final GhostsGroup ghosts = mock(GhostsGroup.class);
	private final GameModel gameModel = mock(GameModel.class);
	private final GameMessaging messaging = mock(GameMessaging.class);
	private final ConnectedPads pads = new ConnectedPads();
	private Ghost krok;
	private LocalRoom room;

	@BeforeEach
	void aRoomWithOneLadybugAndThreeGhosts() {
		paprika.setName("Paprika");
		ladybugs.setActiveCount(1);
		krok = ghost("Krok");
		var three = List.of(krok, ghost("Fizz"), ghost("Blub"));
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
		room = new LocalRoom(players, gameModel, ladybugs, ghosts, messaging, pads);
	}

	private static Ghost ghost(String name) {
		var ghost = mock(Ghost.class);
		when(ghost.getName()).thenReturn(name);
		return ghost;
	}

	private void launchWithKrok() {
		room.apply(KEYBOARD_ARROWS, LEFT);
		room.apply(KEYBOARD_ZQSD, CONFIRM);
		room.apply(KEYBOARD_ARROWS, CONFIRM);
	}

	@Test
	@DisplayName("un fantôme repris puis rendu est annoncé une fois à chaque passage")
	void aGhostTakenOverThenReturnedIsAnnouncedOnce() {
		launchWithKrok();

		when(krok.isTakenOver()).thenReturn(true);
		room.onBeat();
		room.onBeat();
		verify(messaging).addGhostTakenOver("Krok");

		when(krok.isTakenOver()).thenReturn(false);
		room.onBeat();
		room.onBeat();
		verify(messaging).addGhostReturned("Krok");
	}

	@Test
	@DisplayName("rien hors partie, et la reprise est de nouveau annoncée à la partie suivante")
	void takeoversAreOnlyAnnouncedDuringAGame() {
		when(krok.isTakenOver()).thenReturn(true);
		room.apply(KEYBOARD_ARROWS, LEFT);
		room.apply(KEYBOARD_ZQSD, CONFIRM);
		room.onBeat();
		verify(messaging, never()).addGhostTakenOver(any());

		room.apply(KEYBOARD_ARROWS, CONFIRM);
		room.onBeat();
		when(gameModel.isProgramPresentation()).thenReturn(true);
		room.onBeat();
		when(gameModel.isProgramPresentation()).thenReturn(false);
		room.apply(KEYBOARD_ARROWS, CONFIRM);
		room.onBeat();

		verify(messaging, times(2)).addGhostTakenOver("Krok");
	}

	private List<String> characters() {
		return room.seats().stream().map(LocalRoom.Seat::character).toList();
	}

	@Test
	@DisplayName("chaque appareil entre par sa première commande et reçoit un personnage")
	void theFirstCommandSeatsTheDevice() {
		room.apply(KEYBOARD_ARROWS, LEFT);
		room.apply(KEYBOARD_ZQSD, CONFIRM);

		assertThat(characters()).containsExactly("Ladybug", "Krok");
		assertThat(room.seats()).extracting(LocalRoom.Seat::organizer).containsExactly(true, false);
		assertThat(room.contains(KEYBOARD_ZQSD)).isTrue();
		assertThat(room.canLaunch()).isTrue();
	}

	@Test
	@DisplayName("« retour » d'un appareil absent ramène au menu ; présent, il se retire")
	void backLeavesTheRoomOrTheDevice() {
		room.apply(KEYBOARD_ARROWS, BACK);
		verify(gameModel).leaveLobby();

		room.join(KEYBOARD_ARROWS);
		room.apply(KEYBOARD_ARROWS, BACK);

		assertThat(room.seats()).isEmpty();
	}

	@Test
	@DisplayName("changer de personnage saute ceux qui sont pris")
	void changingCharacterSkipsTakenOnes() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		room.apply(KEYBOARD_ZQSD, RIGHT);
		assertThat(characters()).containsExactly("Ladybug", "Fizz");

		room.apply(KEYBOARD_ARROWS, RIGHT);
		assertThat(characters()).containsExactly("Krok", "Fizz");
	}

	@Test
	@DisplayName("avant le premier personnage, on se retire")
	void beforeTheFirstCharacterTheDeviceWithdraws() {
		room.join(KEYBOARD_ARROWS);

		room.apply(KEYBOARD_ARROWS, LEFT);

		assertThat(room.seats()).isEmpty();
	}

	@Test
	@DisplayName("seul le premier arrivé règle le nombre de Ladybug")
	void onlyTheFirstDeviceChangesTheLadybugCount() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		room.apply(KEYBOARD_ZQSD, UP);
		assertThat(room.ladybugCount()).isEqualTo(1);

		room.apply(KEYBOARD_ARROWS, UP);
		room.apply(KEYBOARD_ARROWS, UP);
		assertThat(room.ladybugCount()).isEqualTo(2);
		assertThat(room.canLaunch()).isTrue();

		room.apply(KEYBOARD_ARROWS, DOWN);
		assertThat(room.ladybugCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("le premier arrivé lance : chaque appareil pilote son personnage")
	void theFirstDeviceLaunchesTheGame() {
		room.join(KEYBOARD_ARROWS);
		room.join(KEYBOARD_ZQSD);

		room.apply(KEYBOARD_ZQSD, CONFIRM);
		verify(gameModel, never()).startLocalGame(any());

		room.apply(KEYBOARD_ARROWS, CONFIRM);
		verify(gameModel).startLocalGame(Map.of(KEYBOARD_ARROWS, "Ladybug", KEYBOARD_ZQSD, "Krok"));
	}

	@Test
	@DisplayName("Entrée lance pour l'organisateur au clavier, pas pour un organisateur à la manette")
	void enterLaunchesOnlyForAKeyboardOrganizer() {
		room.launchFromKeyboard();
		room.join(XBOX_PAD_1);
		room.launchFromKeyboard();
		verify(gameModel, never()).startLocalGame(any());

		room.leave(XBOX_PAD_1);
		room.join(KEYBOARD_IJKL);
		room.launchFromKeyboard();
		verify(gameModel).startLocalGame(Map.of(KEYBOARD_IJKL, "Ladybug"));
	}

	@Test
	@DisplayName("après la partie, la salle se rouvre avec les mêmes appareils")
	void theRoomReopensAfterTheGame() {
		room.join(KEYBOARD_ARROWS);
		room.apply(KEYBOARD_ARROWS, CONFIRM);

		room.onBeat();
		room.apply(KEYBOARD_ARROWS, UP);
		assertThat(room.ladybugCount()).isEqualTo(1);

		when(gameModel.isProgramPresentation()).thenReturn(true);
		room.onBeat();
		room.reopen();
		room.apply(KEYBOARD_ARROWS, UP);

		assertThat(room.ladybugCount()).isEqualTo(2);
		assertThat(characters()).containsExactly("Ladybug");
		assertThat(room.canLaunch()).isTrue();
	}

	@Test
	@DisplayName("« + » fait entrer les groupes de touches un à un, « − » retire le dernier arrivé")
	void plusAndMinusManageThePlayers() {
		room.removeLastPlayer();
		room.join(XBOX_PAD_1);
		for (var press = 0; press < 4; press++) {
			room.addKeyboardPlayer();
		}

		assertThat(room.seats()).extracting(LocalRoom.Seat::device).containsExactly(XBOX_PAD_1, KEYBOARD_ARROWS,
		        KEYBOARD_ZQSD, KEYBOARD_IJKL);

		room.removeLastPlayer();

		assertThat(room.contains(KEYBOARD_IJKL)).isFalse();
		assertThat(room.seats()).hasSize(3);
	}

	@Test
	@DisplayName("la souris ajoute et retire un Ladybug sans dépasser les limites")
	void theMouseChangesTheLadybugCountWithinItsLimits() {
		assertThat(room.canRemoveLadybug()).isFalse();
		assertThat(room.canAddLadybug()).isTrue();

		room.changeLadybugCount(1);

		assertThat(room.ladybugCount()).isEqualTo(2);
		assertThat(room.canAddLadybug()).isFalse();
		assertThat(room.canRemoveLadybug()).isTrue();

		room.changeLadybugCount(1);
		assertThat(room.ladybugCount()).isEqualTo(2);

		room.changeLadybugCount(-1);
		assertThat(room.ladybugCount()).isEqualTo(1);
	}

	@Test
	@DisplayName("à l'ouverture, les flèches tiennent déjà le premier Ladybug")
	void theRoomOpensWithTheArrowsOnTheFirstLadybug() {
		room.reopen();
		room.reopen();

		assertThat(devices()).containsExactly(KEYBOARD_ARROWS);
		assertThat(characters()).containsExactly("Ladybug");
	}

	@Test
	@DisplayName("le personnage suivant et précédent sautent ceux qui sont pris et ne font pas sortir")
	void selectingACharacterSkipsTheTakenOnesAndNeverLeaves() {
		room.reopen();

		room.selectCharacter(KEYBOARD_ARROWS, -1);
		assertThat(characters()).containsExactly("Blub");
		room.selectCharacter(KEYBOARD_ARROWS, 1);
		assertThat(characters()).containsExactly("Ladybug");

		room.addPlayer();
		room.selectCharacter(KEYBOARD_ARROWS, 1);
		assertThat(characters()).containsExactly("Fizz", "Krok");
	}

	@Test
	@DisplayName("une commande déjà prise s'échange sans toucher aux personnages")
	void selectingATakenDeviceExchangesThem() {
		room.reopen();
		room.addPlayer();

		room.selectDevice(KEYBOARD_ARROWS, 1);

		assertThat(devices()).containsExactly(KEYBOARD_ZQSD, KEYBOARD_ARROWS);
		assertThat(characters()).containsExactly("Ladybug", "Krok");
	}

	@Test
	@DisplayName("seules les manettes branchées sont proposées")
	void onlyConnectedPadsAreOffered() {
		room.reopen();
		room.selectDevice(KEYBOARD_ARROWS, -1);
		assertThat(devices()).containsExactly(KEYBOARD_IJKL);

		pads.note(List.of(XBOX_PAD_2));
		room.selectDevice(KEYBOARD_IJKL, 1);

		assertThat(devices()).containsExactly(XBOX_PAD_2);
	}

	@Test
	@DisplayName("« + » s'arrête quand la salle est pleine, « − » quand il reste un joueur")
	void addingAndRemovingPlayersStayWithinLimits() {
		room.reopen();
		assertThat(room.canRemovePlayer()).isFalse();
		room.removeLastPlayer();
		assertThat(room.seats()).hasSize(1);

		room.addPlayer();
		room.addPlayer();
		room.addPlayer();

		assertThat(room.canAddPlayer()).isFalse();
		assertThat(room.seats()).hasSize(3);
		assertThat(room.canRemovePlayer()).isTrue();
	}

	@Test
	@DisplayName("on ne retire pas un Ladybug s'il faut alors priver quelqu'un de personnage")
	void aLadybugCannotBeRemovedFromAFullRoom() {
		room.reopen();
		room.changeLadybugCount(1);
		for (var i = 0; i < 3; i++) {
			room.addPlayer();
		}
		pads.note(List.of(XBOX_PAD_1));
		room.addPlayer();

		assertThat(room.seats()).hasSize(4);
		assertThat(room.canRemoveLadybug()).isFalse();
	}

	@Test
	@DisplayName("« Jouer » lance la partie même sans joueur sur un Ladybug")
	void theButtonStartsTheGameWithMonstersOnly() {
		room.reopen();
		room.selectCharacter(KEYBOARD_ARROWS, 1);

		room.launch();

		verify(gameModel).startLocalGame(Map.of(KEYBOARD_ARROWS, "Krok"));
	}

	@Test
	@DisplayName("« Jouer » ne fait rien dans une salle vide")
	void theButtonDoesNothingInAnEmptyRoom() {
		room.launch();

		verify(gameModel, never()).startLocalGame(any());
	}

	private List<InputSource> devices() {
		return room.seats().stream().map(LocalRoom.Seat::device).toList();
	}
}
