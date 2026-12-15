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
import static org.mockito.ArgumentMatchers.anyInt;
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
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.ServerMessage;

/** La salle d'attente (étapes W6a et W6b). */
class WaitingRoomTest {
	/** La musique de début de niveau : 4 s, soit 100 battements. */
	private static final long STARTING_MILLIS = 4_000;
	private static final int STARTING_BEATS = 101;
	private static final List<String> GHOSTS = List.of("Krok", "Fizz", "Blub", "Zorg");

	private final GameLoop gameLoop = mock(GameLoop.class);
	private final GameModel gameModel = mock(GameModel.class);
	private final LadybugsGroup ladybugs = fourLadybugs();
	private final GhostsGroup ghostsGroup = mock(GhostsGroup.class);
	private final Lobby lobby = mock(Lobby.class);
	private final ConnectedPlayers players = new ConnectedPlayers(ghostsGroup, ladybugs, mock(PlayerInputs.class), lobby);
	private final List<ServerMessage> published = new ArrayList<>();
	private final Queue<Runnable> commands = new ArrayDeque<>();
	private final Runnable refused = mock(Runnable.class);
	private final List<String> told = new ArrayList<>();
	private final WaitingRoom room = new WaitingRoom(gameLoop, players, gameModel, ladybugs, () -> GHOSTS, 4, published::add,
	        (character, message) -> told.add(character + " <- " + message),
	        STARTING_MILLIS);

	private static LadybugsGroup fourLadybugs() {
		var all = new ArrayList<Ladybug>();
		var names = List.of(PlayerInputs.LADYBUG, "Paprika", "Pickle", "Bubulle");
		for (var i = 0; i < 4; i++) {
			var ladybug = new Ladybug();
			ladybug.setName(names.get(i));
			ladybug.setColor(LadybugColor.values()[i]);
			all.add(ladybug);
		}
		var group = new LadybugsGroup(all);
		group.setActiveCount(1);
		return group;
	}

	@BeforeEach
	void presentationWithFourGhosts() {
		when(gameModel.chooseLadybugCount(anyInt())).thenAnswer(call -> {
			int count = call.getArgument(0);
			if (count < 1 || count > 4) {
				return false;
			}
			ladybugs.setActiveCount(count);
			return true;
		});
		when(gameModel.chooseLadybugColor(anyInt(), any())).thenAnswer(call -> ladybugs.getLadybugs().size() > 1
		        && ladybugs.chooseColor(call.getArgument(0), call.getArgument(1)));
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
		        new ServerMessage.Player("bob", "Krok", false, false));
		assertThat(state().characters()).startsWith(PlayerInputs.LADYBUG, "Krok");
		assertThat(state().canStart()).isFalse();
		assertThat(state().expectedPlayers()).isZero();
		assertThat(state().maxPlayers()).isEqualTo(4);
	}

	@Test
	void nothingStartsByItself() {
		join("anna");
		expect("anna", 1);
		ready("anna");

		beats(STARTING_BEATS * 2);

		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void theGameStartsAsSoonAsTheOrganizerAsks() {
		join("anna", "bob");
		ready("anna", "bob");
		assertThat(state().players()).extracting(ServerMessage.Player::ready).containsExactly(true, true);
		assertThat(state().countdown()).isZero();

		start("anna");

		verify(gameModel).startWithHumanGhosts(List.of("Krok"));
		assertThat(state().canStart()).isFalse();
		assertThat(state().countdown()).isEqualTo(5);
	}

	@Test
	void theCountdownEndsWhenTheCharactersCanMove() {
		join("anna");
		ready("anna");
		start("anna");
		when(gameModel.isProgramPresentation()).thenReturn(false);

		beats(26);
		assertThat(state().countdown()).isEqualTo(3);
		beats(50);
		assertThat(state().countdown()).isEqualTo(1);
		beats(24);
		assertThat(state().countdown()).isEqualTo(1);
		beats(1);
		assertThat(state().countdown()).isZero();
		var messages = published.size();
		beats(STARTING_BEATS);
		assertThat(published).hasSize(messages);
	}

	@Test
	void aNewPlayerDoesNotStopTheCountdown() {
		join("anna");
		ready("anna");
		start("anna");
		when(gameModel.isProgramPresentation()).thenReturn(false);

		join("bob");

		assertThat(state().countdown()).isEqualTo(5);
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, null);
	}

	@Test
	void theExtraArrivalsWatchUntilASeatIsFree() {
		join("anna");
		expect("anna", 2);
		join("bob", "carl");

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Krok", null);
		choose("carl", "Fizz");
		verify(refused).run();

		room.leave("bob");
		run();

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Krok");
	}

	@Test
	void aRaisedCountGivesASeatToThoseWhoWait() {
		join("anna");
		expect("anna", 1);
		join("bob");

		expect("anna", 2);

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Krok");
	}

	@Test
	void theLastArrivalsGiveTheirSeatBackWhenTheCountIsLower() {
		join("anna", "bob", "carl");

		expect("anna", 2);
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Krok", null);

		expect("anna", 1);
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, null, null);
	}

	@Test
	void aPlayerWhoChoosesToWatchKeepsWatching() {
		join("anna", "bob");

		choose("bob", null);
		expect("anna", 3);

		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, null);
		choose("bob", "Fizz");
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Fizz");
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
		choose("bob", "Krok");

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
		// la partie est lancée : un second « Lancer » est refusé
		start("anna");
		verify(refused, times(3)).run();
		verify(gameModel).startWithHumanGhosts(List.of("Krok"));
	}

	@Test
	void aPlayerCannotWithdrawOnceTheGameIsLaunched() {
		join("anna", "bob");
		ready("anna", "bob");
		start("anna");

		notReady("bob");

		verify(refused).run();
		verify(gameModel).startWithHumanGhosts(any());
	}

	@Test
	void changingTheCharacterCancelsTheConfirmation() {
		join("anna", "bob");
		ready("anna", "bob");

		choose("bob", "Fizz");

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
		choose("anna", "Krok");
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
		when(gameModel.isProgramPresentation()).thenReturn(false);

		join("bob");
		choose("anna", "Krok");
		expect("anna", 2);
		ready("anna");
		start("anna");
		beats(1);

		verify(refused, times(4)).run();
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, null);

		when(gameModel.isProgramPresentation()).thenReturn(true);
		beats(STARTING_BEATS * 2);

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
		when(gameModel.chooseSettings(true, 2, false)).thenReturn(true);
		join("anna", "bob");

		room.settings("anna", true, 2, false, refused);
		run();
		verify(refused, never()).run();

		room.settings("bob", true, 2, false, refused);
		room.settings("anna", false, 99, false, refused);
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

	private void ladybugCount(String account, int count) {
		room.setLadybugCount(account, count, refused);
		run();
	}

	@Test
	void theLadybugsInPlayAreTheCharactersToChoose() {
		join("anna");

		assertThat(state().characters()).startsWith(PlayerInputs.LADYBUG, "Krok");
		assertThat(state().ladybugs()).containsExactly(new ServerMessage.LadybugSeat("Ladybug", LadybugColor.BLUE, false));
		assertThat(state().maxPlayers()).isEqualTo(4);

		ladybugCount("anna", 3);

		assertThat(state().characters()).startsWith("Ladybug", "Paprika", "Pickle", "Krok");
		assertThat(state().ladybugs()).extracting(ServerMessage.LadybugSeat::name)
		        .containsExactly("Ladybug", "Paprika", "Pickle");
		assertThat(state().maxPlayers()).isEqualTo(6);
	}

	@Test
	void theGameStartsOnlyWhenEveryLadybugInPlayHasAPlayer() {
		join("anna", "bob");
		ladybugCount("anna", 2);
		choose("anna", "Krok");
		choose("bob", "Paprika");
		ready("anna", "bob");

		// le Ladybug bleu n'a pas de joueur : la partie ne peut pas partir
		assertThat(state().canStart()).isFalse();
		start("anna");
		verify(refused).run();
		verify(gameModel, never()).startWithHumanGhosts(any());

		choose("anna", PlayerInputs.LADYBUG);
		ready("anna");

		assertThat(state().canStart()).isTrue();
	}

	@Test
	void aLadybugLeftWithoutPlayerWhenSomeoneLeavesBlocksTheStart() {
		join("anna", "bob");
		ladybugCount("anna", 2);
		ready("anna", "bob");
		assertThat(state().canStart()).isTrue();

		room.leave("bob");
		run();

		assertThat(state().canStart()).isFalse();
	}

	@Test
	void aLadybugNoLongerInPlayIsGivenBackAndItsPlayerKeepsWatching() {
		join("anna", "bob");
		ladybugCount("anna", 3);
		choose("bob", "Pickle");
		ready("bob");

		ladybugCount("anna", 1);

		assertThat(players.characterOf("bob")).contains("Krok");
		assertThat(state().ladybugs()).hasSize(1);
		assertThat(state().players().get(1).ready()).isFalse();
	}

	@Test
	void theExpectedCountFollowsTheLowerMaximum() {
		join("anna");
		ladybugCount("anna", 3);
		expect("anna", 6);

		ladybugCount("anna", 1);

		assertThat(state().expectedPlayers()).isEqualTo(4);
	}

	@Test
	void onlyTheOrganizerChoosesAPossibleLadybugCountBeforeTheGame() {
		join("anna", "bob");

		ladybugCount("bob", 2);
		ladybugCount("anna", 5);
		verify(refused, times(2)).run();

		choose("anna", PlayerInputs.LADYBUG);
		ready("anna", "bob");
		start("anna");
		ladybugCount("anna", 2);
		verify(refused, times(3)).run();
	}

	@Test
	void theOrganizerChoosesTheColorOfALadybug() {
		join("anna", "bob");
		ladybugCount("anna", 2);

		room.chooseColor("anna", "Paprika", LadybugColor.BLUE, refused);
		run();

		assertThat(state().ladybugs()).containsExactly(new ServerMessage.LadybugSeat("Ladybug", LadybugColor.RED, false),
		        new ServerMessage.LadybugSeat("Paprika", LadybugColor.BLUE, false));
		verify(refused, never()).run();
	}

	@Test
	void aColorIsRefusedForANonOrganizerAnUnknownLadybugAloneOrDuringAGame() {
		join("anna", "bob");

		room.chooseColor("anna", "Ladybug", LadybugColor.RED, refused);
		ladybugCount("anna", 2);
		room.chooseColor("bob", "Paprika", LadybugColor.RED, refused);
		room.chooseColor("anna", "Pickle", LadybugColor.RED, refused);
		room.chooseColor("anna", "Krok", LadybugColor.RED, refused);
		run();
		verify(refused, times(4)).run();

		ready("anna", "bob");
		start("anna");
		room.chooseColor("anna", "Paprika", LadybugColor.RED, refused);
		run();
		verify(refused, times(5)).run();
	}

	private void pilot(String account, String character, boolean computer) {
		room.setLadybugPilot(account, character, computer, refused);
		run();
	}

	@Test
	void theOrganizerGivesALadybugToTheComputerAndNobodyElseCanTakeIt() {
		join("anna", "bob");
		ladybugCount("anna", 2);

		pilot("anna", "Paprika", true);

		assertThat(state().ladybugs()).extracting(ServerMessage.LadybugSeat::computer).containsExactly(false, true);
		assertThat(ladybugs.getLadybugs().get(1).isComputed()).isTrue();
		assertThat(seats()).containsExactly(PlayerInputs.LADYBUG, "Krok");
		choose("bob", "Paprika");
		verify(refused).run();
		ready("anna", "bob");
		assertThat(state().canStart()).isTrue();
	}

	@Test
	void aPlayerHoldingALadybugGivenToTheComputerGivesItBackAndTakesAnotherCharacter() {
		join("anna", "bob");
		ladybugCount("anna", 2);
		ready("anna");

		pilot("anna", PlayerInputs.LADYBUG, true);

		assertThat(seats()).containsExactly("Krok", "Paprika");
		assertThat(state().players()).extracting(ServerMessage.Player::ready).containsExactly(false, false);
	}

	@Test
	void theGameNeedsAtLeastOneHumanPlayer() {
		join("anna");
		pilot("anna", PlayerInputs.LADYBUG, true);
		choose("anna", null);
		ready("anna");

		assertThat(state().canStart()).isFalse();

		choose("anna", "Krok");
		ready("anna");

		assertThat(state().canStart()).isTrue();
	}

	@Test
	void aLadybugGivenBackToThePlayersIsNoMoreComputed() {
		join("anna");
		ladybugCount("anna", 2);
		pilot("anna", "Paprika", true);

		pilot("anna", "Paprika", false);

		assertThat(ladybugs.getLadybugs().get(1).isComputed()).isFalse();
		assertThat(state().ladybugs()).extracting(ServerMessage.LadybugSeat::computer).containsExactly(false, false);
	}

	@Test
	void theComputerSeatsFollowTheLadybugCount() {
		join("anna");
		ladybugCount("anna", 3);
		pilot("anna", "Pickle", true);

		ladybugCount("anna", 2);
		ladybugCount("anna", 3);

		assertThat(state().ladybugs()).extracting(ServerMessage.LadybugSeat::computer)
		        .containsExactly(false, false, false);
	}

	@Test
	void theLadybugPilotIsRefusedForANonOrganizerAnUnknownLadybugOrDuringAGame() {
		join("anna", "bob");
		ladybugCount("anna", 2);

		room.setLadybugPilot("bob", "Paprika", true, refused);
		room.setLadybugPilot("anna", "Pickle", true, refused);
		room.setLadybugPilot("anna", "Krok", true, refused);
		run();
		verify(refused, times(3)).run();

		ready("anna", "bob");
		start("anna");
		room.setLadybugPilot("anna", "Paprika", true, refused);
		run();
		verify(refused, times(4)).run();
	}

	@Test
	void afterTheGameOnlyTheSeatsOfTheComputerStayComputed() {
		join("anna", "bob");
		ladybugCount("anna", 3);
		pilot("anna", "Paprika", true);
		choose("bob", "Pickle");
		ready("anna", "bob");
		start("anna");
		// un joueur parti en cours de partie : son Ladybug est repris par l'ordinateur
		ladybugs.getLadybugs().get(2).setComputed(true);
		when(gameModel.isProgramPresentation()).thenReturn(false);
		beats(1);

		when(gameModel.isProgramPresentation()).thenReturn(true);
		beats(1);

		assertThat(ladybugs.getLadybugs()).extracting(Ladybug::isComputed).containsExactly(false, true, false);
	}

	private void startGameWithAnna() {
		join("anna");
		ready("anna");
		start("anna");
		when(gameModel.isProgramPresentation()).thenReturn(false);
	}

	@Test
	void theComputerTakesOverTheLadybugOfAPlayerWhoLeavesDuringTheGame() {
		join("anna", "bob");
		ladybugCount("anna", 2);
		ready("anna", "bob");
		start("anna");
		when(gameModel.isProgramPresentation()).thenReturn(false);

		room.leave("anna");
		run();

		assertThat(ladybugs.getLadybugs().get(0).isComputed()).isTrue();
		assertThat(ladybugs.getLadybugs().get(1).isComputed()).isFalse();
		verify(gameModel, never()).forceStopGame();
	}

	@Test
	void theGameStopsWhenNoHumanPlayerIsLeft() {
		startGameWithAnna();
		join("watcher");
		choose("watcher", null);

		room.leave("anna");
		run();

		verify(gameModel).forceStopGame();
	}

	@Test
	void leavingTheRoomOutsideAGameStopsNothing() {
		join("anna", "bob");

		room.leave("bob");
		run();

		verify(gameModel, never()).forceStopGame();
		assertThat(ladybugs.getLadybugs().get(0).isComputed()).isFalse();
	}

	@Test
	void aPlayerIsToldOnceWhenTheComputerTakesHisGhostAndOnceWhenHeGetsItBack() {
		join("anna", "bob");
		ready("anna", "bob");
		start("anna");
		when(gameModel.isProgramPresentation()).thenReturn(false);
		var krok = ghostsGroup.getGhosts().get(0);
		beats(STARTING_BEATS + 1);
		assertThat(told).isEmpty();

		when(krok.isTakenOver()).thenReturn(true);
		beats(3);
		assertThat(told).containsExactly("Krok <- Notice[code=GHOST_TAKEN_OVER]");

		when(krok.isTakenOver()).thenReturn(false);
		beats(3);
		assertThat(told).containsExactly("Krok <- Notice[code=GHOST_TAKEN_OVER]",
		        "Krok <- Notice[code=GHOST_RETURNED]");
	}

	@Test
	void noOneIsToldAboutAGhostTakenOverBeforeTheGameStarts() {
		join("anna", "bob");
		when(ghostsGroup.getGhosts().get(0).isTakenOver()).thenReturn(true);

		beats(3);

		assertThat(told).isEmpty();
	}
}
