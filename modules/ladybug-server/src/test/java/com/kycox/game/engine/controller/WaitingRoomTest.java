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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.ServerMessage;

/** La salle d'attente (étapes W6a et W6b). */
class WaitingRoomTest {
	private static final int COUNTDOWN_BEATS = 75;
	private static final List<String> GHOSTS = List.of("Blinky", "Pinky", "Inky", "Clyde");

	private final GameLoop gameLoop = mock(GameLoop.class);
	private final GameModel gameModel = mock(GameModel.class);
	private final GhostsGroup ghostsGroup = mock(GhostsGroup.class);
	private final Lobby lobby = mock(Lobby.class);
	private final ConnectedPlayers players = new ConnectedPlayers(ghostsGroup, mock(PlayerInputs.class), lobby);
	private final List<ServerMessage> published = new ArrayList<>();
	private final Queue<Runnable> commands = new ArrayDeque<>();
	private final Runnable refused = mock(Runnable.class);
	private final WaitingRoom room = new WaitingRoom(gameLoop, players, gameModel, () -> GHOSTS, 4, published::add);

	@BeforeEach
	void presentationWithFourGhosts() {
		var ghosts = GHOSTS.stream().map(name -> {
			var ghost = mock(Ghost.class);
			when(ghost.getName()).thenReturn(name);
			return ghost;
		}).toList();
		when(ghostsGroup.getGhosts()).thenReturn(ghosts);
		when(lobby.maxHumanGhosts()).thenReturn(3);
		when(gameModel.isProgramPresentation()).thenReturn(true);
		doAnswer(invocation -> commands.add(invocation.getArgument(0))).when(gameLoop).submit(any());
	}

	private void run() {
		while (!commands.isEmpty()) {
			commands.poll().run();
		}
	}

	private void join(String... accounts) {
		for (var account : accounts) {
			room.join(account);
		}
		run();
	}

	private void expect(String account, int count) {
		room.expect(account, count, refused);
		run();
	}

	private void choose(String account, String character) {
		room.choose(account, character, refused);
		run();
	}

	private void ready(String... accounts) {
		for (var account : accounts) {
			room.ready(account, true, refused);
		}
		run();
	}

	private void notReady(String account) {
		room.ready(account, false, refused);
		run();
	}

	private void start(String account) {
		room.start(account, refused);
		run();
	}

	private void beats(int count) {
		for (var i = 0; i < count; i++) {
			room.onBeat();
			run();
		}
	}

	private ServerMessage.LobbyState state() {
		return (ServerMessage.LobbyState) published.get(published.size() - 1);
	}

	private List<String> seats() {
		return state().players().stream().map(ServerMessage.Player::character).toList();
	}

	@Test
	void theFirstArrivalIsTheOrganizerAndHoldsLadybug() {
		join("anna", "bob");

		assertThat(state().players()).containsExactly(
		        new ServerMessage.Player("anna", PlayerInputs.LADYBUG, false, true),
		        new ServerMessage.Player("bob", "Blinky", false, false));
		assertThat(state().characters()).startsWith(PlayerInputs.LADYBUG, "Blinky");
		assertThat(state().canStart()).isFalse();
		assertThat(state().expectedPlayers()).isZero();
		assertThat(state().maxPlayers()).isEqualTo(4);
	}

	@Test
	void nothingStartsByItself() {
		join("anna");
		expect("anna", 1);
		ready("anna");

		beats(COUNTDOWN_BEATS * 2);

		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void theGameStartsThreeSecondsAfterTheOrganizerAsks() {
		join("anna", "bob");
		ready("anna", "bob");
		assertThat(state().players()).extracting(ServerMessage.Player::ready).containsExactly(true, true);
		assertThat(state().countdown()).isZero();

		start("anna");
		assertThat(state().countdown()).isEqualTo(3);
		beats(25);
		assertThat(state().countdown()).isEqualTo(2);
		beats(COUNTDOWN_BEATS - 26);
		verify(gameModel, never()).startWithHumanGhosts(any());
		beats(1);

		verify(gameModel).startWithHumanGhosts(List.of("Blinky"));
		assertThat(state().countdown()).isZero();
		assertThat(state().canStart()).isFalse();
	}

	@Test
	void theCountdownWaitsForThePresentationScreen() {
		when(gameModel.isProgramPresentation()).thenReturn(false);
		join("anna");
		ready("anna");
		when(gameModel.isProgramPresentation()).thenReturn(true, false);
		start("anna");

		beats(COUNTDOWN_BEATS * 2);

		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void aNewPlayerCancelsTheCountdown() {
		join("anna");
		ready("anna");
		start("anna");

		join("bob");
		beats(COUNTDOWN_BEATS);

		assertThat(state().countdown()).isZero();
		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void aDepartureJustBeforeTheStartCancelsIt() {
		join("anna", "bob");
		ready("anna", "bob");
		start("anna");
		beats(COUNTDOWN_BEATS - 1);

		room.onBeat();
		var launch = commands.poll();
		room.leave("anna");
		run();
		launch.run();

		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void theExtraArrivalsWatchUntilASeatIsFree() {
		join("anna");
		expect("anna", 2);
		join("bob", "carl");

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Blinky", null);
		choose("carl", "Pinky");
		verify(refused).run();

		room.leave("bob");
		run();

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Blinky");
	}

	@Test
	void aRaisedCountGivesASeatToThoseWhoWait() {
		join("anna");
		expect("anna", 1);
		join("bob");

		expect("anna", 2);

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Blinky");
	}

	@Test
	void theLastArrivalsGiveTheirSeatBackWhenTheCountIsLower() {
		join("anna", "bob", "carl");

		expect("anna", 2);
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Blinky", null);

		expect("anna", 1);
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, null, null);
	}

	@Test
	void aPlayerWhoChoosesToWatchKeepsWatching() {
		join("anna", "bob");

		choose("bob", null);
		expect("anna", 3);

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, null);
		choose("bob", "Pinky");
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Pinky");
		verify(refused, never()).run();
	}

	@Test
	void aSeatGivenBackGoesToSomeoneWhoWaits() {
		join("anna");
		expect("anna", 1);
		join("bob");

		choose("anna", null);

		assertThat(seats()).containsExactly(null, PlayerInputs.LADYBUG);
	}

	@Test
	void aTakenCharacterIsRefusedAndTheSameOneChangesNothing() {
		join("anna", "bob");
		var messages = published.size();

		choose("bob", PlayerInputs.LADYBUG);
		choose("bob", "Blinky");

		verify(refused).run();
		assertThat(published).hasSize(messages);
	}

	@Test
	void onlyTheOrganizerChoosesAPossibleCount() {
		join("anna", "bob");

		expect("bob", 2);
		expect("anna", 0);
		expect("anna", 5);

		verify(refused, times(3)).run();
		assertThat(state().expectedPlayers()).isZero();
	}

	@Test
	void theNextOneTakesOverAndAnEmptyRoomForgetsTheCount() {
		join("anna", "bob");
		expect("anna", 3);

		room.leave("anna");
		run();
		assertThat(state().players()).extracting(ServerMessage.Player::organizer).containsExactly(true);

		room.leave("bob");
		run();
		assertThat(state().expectedPlayers()).isZero();
	}

	@Test
	void theOrganizerStartsOnlyWhenEveryPlayerIsReady() {
		join("anna", "bob");
		expect("anna", 4);
		ready("anna");

		start("anna");
		assertThat(state().canStart()).isFalse();
		ready("bob");
		start("bob");
		verify(refused, times(2)).run();
		start("anna");
		assertThat(state().canStart()).isTrue();
		start("anna");
		verify(refused, times(3)).run();
		beats(COUNTDOWN_BEATS);

		verify(gameModel).startWithHumanGhosts(List.of("Blinky"));
	}

	@Test
	void aPlayerWhoIsNoLongerReadyCancelsTheCountdown() {
		join("anna", "bob");
		ready("anna", "bob");
		start("anna");

		notReady("bob");
		beats(COUNTDOWN_BEATS);

		assertThat(state().countdown()).isZero();
		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void changingTheCharacterCancelsTheConfirmation() {
		join("anna", "bob");
		ready("anna", "bob");

		choose("bob", "Pinky");

		assertThat(state().players()).extracting(ServerMessage.Player::ready).containsExactly(true, false);
		assertThat(state().canStart()).isFalse();
	}

	@Test
	void aSpectatorNeverConfirmsAndDoesNotStopTheStart() {
		join("anna", "bob");
		ready("bob");
		choose("bob", null);
		ready("bob");

		verify(refused).run();
		ready("anna");
		assertThat(state().players()).extracting(ServerMessage.Player::ready).containsExactly(true, false);
		assertThat(state().canStart()).isTrue();
	}

	@Test
	void confirmingTwiceChangesNothing() {
		join("anna");
		ready("anna");
		var messages = published.size();

		ready("anna");

		assertThat(published).hasSize(messages);
	}

	@Test
	void aSeatTakenBackLosesItsConfirmation() {
		join("anna", "bob");
		ready("anna", "bob");

		expect("anna", 1);
		expect("anna", 2);

		assertThat(state().players()).extracting(ServerMessage.Player::ready).containsExactly(true, false);
	}

	@Test
	void noGameStartsWithoutLadybugOrOutsideThePresentation() {
		join("anna");
		choose("anna", "Blinky");
		room.start("anna", refused);
		run();
		assertThat(state().canStart()).isFalse();
		choose("anna", PlayerInputs.LADYBUG);
		ready("anna");
		when(gameModel.isProgramPresentation()).thenReturn(false);
		room.start("anna", refused);
		run();

		verify(refused, times(2)).run();
		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void duringAGameNothingChangesAndEveryoneConfirmsAgainAfterIt() {
		join("anna");
		expect("anna", 1);
		ready("anna");
		start("anna");
		beats(COUNTDOWN_BEATS);
		when(gameModel.isProgramPresentation()).thenReturn(false);

		join("bob");
		choose("anna", "Blinky");
		expect("anna", 2);
		ready("anna");
		start("anna");
		beats(1);

		verify(refused, times(4)).run();
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, null);

		when(gameModel.isProgramPresentation()).thenReturn(true);
		beats(COUNTDOWN_BEATS * 2);

		assertThat(state().countdown()).isZero();
		assertThat(state().players()).extracting(ServerMessage.Player::ready).containsExactly(false, false);
		verify(gameModel, times(1)).startWithHumanGhosts(any());
		// l'ordinateur a repris les fantômes, une seule fois, au retour dans la salle
		verify(ghostsGroup).setAllComputed();
	}

	@Test
	void aDepartureDuringAGameFreesNoSeatBeforeItsEnd() {
		join("anna");
		expect("anna", 1);
		join("bob");
		ready("anna");
		start("anna");
		beats(COUNTDOWN_BEATS);
		when(gameModel.isProgramPresentation()).thenReturn(false);

		room.leave("anna");
		run();
		assertThat(seats()).containsExactly((String) null);

		when(gameModel.isProgramPresentation()).thenReturn(true);
		beats(1);

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG);
	}

	@Test
	void onlyTheOrganizerSetsTheGameBeforeItStarts() {
		when(gameModel.chooseSettings(true, 2)).thenReturn(true);
		join("anna", "bob");

		room.settings("anna", true, 2, refused);
		run();
		verify(refused, never()).run();

		room.settings("bob", true, 2, refused);
		room.settings("anna", false, 99, refused);
		run();
		verify(refused, times(2)).run();
	}

	@Test
	void someoneWhoNeverEnteredTakesNoSeatAndChangesNothingByLeaving() {
		choose("visitor", PlayerInputs.LADYBUG);

		verify(refused).run();
		assertThat(players.characterOf("visitor")).isEmpty();

		room.leave("visitor");
		run();

		assertThat(published).isEmpty();
	}
}
