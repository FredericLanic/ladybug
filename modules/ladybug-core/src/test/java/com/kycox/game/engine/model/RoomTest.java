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
package com.kycox.game.engine.model;

import static com.kycox.game.engine.model.Room.Result.CHANGED;
import static com.kycox.game.engine.model.Room.Result.REFUSED;
import static com.kycox.game.engine.model.Room.Result.UNCHANGED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/** Les règles de la salle, avant et pendant une partie. */
class RoomTest {
	private static final List<String> GHOSTS = List.of("Krok", "Fizz", "Blub", "Zorg");
	private static final String BLUE = PlayerInputs.LADYBUG_NAME;

	private final LadybugsGroup ladybugs = fourLadybugs();
	private final GhostsGroup ghostsGroup = mock(GhostsGroup.class);
	private final ConnectedPlayers players = new ConnectedPlayers(ghostsGroup, ladybugs, mock(PlayerInputs.class));
	private final Room room = new Room(players, ladybugs, () -> GHOSTS, 4);

	private static LadybugsGroup fourLadybugs() {
		var all = new ArrayList<Ladybug>();
		var names = List.of(BLUE, "Paprika", "Pickle", "Bubulle");
		for (var i = 0; i < names.size(); i++) {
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
	void fourGhosts() {
		var ghosts = GHOSTS.stream().map(name -> {
			var ghost = mock(Ghost.class);
			when(ghost.getName()).thenReturn(name);
			return ghost;
		}).toList();
		when(ghostsGroup.getGhosts()).thenReturn(ghosts);
	}

	private void join(String... ids) {
		for (var id : ids) {
			room.join(id);
		}
	}

	private void ready(String... ids) {
		for (var id : ids) {
			room.ready(id, true);
		}
	}

	private void ladybugCount(int count) {
		ladybugs.setActiveCount(count);
		room.adaptToLadybugCount();
	}

	private List<String> seats() {
		return room.members().stream().map(Room.Member::character).toList();
	}

	private List<Boolean> confirmations() {
		return room.members().stream().map(Room.Member::ready).toList();
	}

	private List<Boolean> computed() {
		return ladybugs.getLadybugs().stream().map(Ladybug::isComputed).toList();
	}

	@Test
	void theFirstArrivalIsTheOrganizerAndHoldsTheFirstLadybug() {
		join("anna", "bob");

		assertThat(room.members()).containsExactly(new Room.Member("anna", BLUE, false, true),
		        new Room.Member("bob", "Krok", false, false));
		assertThat(room.characters()).containsExactly(BLUE, "Krok", "Fizz", "Blub", "Zorg");
		assertThat(room.maxPlayers()).isEqualTo(4);
		assertThat(room.expectedPlayers()).isZero();
	}

	@Test
	void onlyTheOrganizerSetsUpTheGameBeforeItStarts() {
		join("anna", "bob");

		assertThat(room.canSetUp("anna")).isTrue();
		assertThat(room.canSetUp("bob")).isFalse();
		ready("anna", "bob");
		room.launch();
		assertThat(room.canSetUp("anna")).isFalse();
	}

	@Test
	void theExpectedCountLimitsTheSeats() {
		join("anna", "bob", "carl");

		assertThat(room.expect("anna", 2)).isTrue();

		assertThat(seats()).containsExactly(BLUE, "Krok", null);
		assertThat(room.choose("carl", "Fizz")).isEqualTo(REFUSED);
		room.leave("bob");
		assertThat(seats()).containsExactly(BLUE, "Krok");
	}

	@Test
	void anImpossibleExpectedCountIsRefused() {
		join("anna", "bob");

		assertThat(room.expect("bob", 2)).isFalse();
		assertThat(room.expect("anna", 0)).isFalse();
		assertThat(room.expect("anna", 5)).isFalse();
		assertThat(room.expectedPlayers()).isZero();
	}

	@Test
	void anEmptyRoomForgetsTheExpectedCount() {
		join("anna");
		room.expect("anna", 3);

		assertThat(room.leave("anna")).isTrue();

		assertThat(room.expectedPlayers()).isZero();
	}

	@Test
	void theNextMemberBecomesTheOrganizer() {
		join("anna", "bob");

		room.leave("anna");

		assertThat(room.members()).extracting(Room.Member::organizer).containsExactly(true);
	}

	@Test
	void aSeatGivenBackGoesToSomeoneWhoWaits() {
		join("anna");
		room.expect("anna", 1);
		join("bob");

		room.choose("anna", null);

		assertThat(seats()).containsExactly(null, BLUE);
	}

	@Test
	void leavingWithoutHavingEnteredChangesNothing() {
		assertThat(room.leave("visitor")).isFalse();
		assertThat(room.choose("visitor", BLUE)).isEqualTo(REFUSED);
	}

	@Test
	void aMemberWhoChoosesToWatchKeepsWatchingUntilHePicksACharacter() {
		join("anna", "bob");

		assertThat(room.choose("bob", null)).isEqualTo(CHANGED);
		room.expect("anna", 3);

		assertThat(seats()).containsExactly(BLUE, null);
		assertThat(room.choose("bob", "Fizz")).isEqualTo(CHANGED);
		assertThat(seats()).containsExactly(BLUE, "Fizz");
	}

	@Test
	void choosingWhatOneAlreadyHasChangesNothingAndATakenCharacterIsRefused() {
		join("anna", "bob");

		assertThat(room.choose("bob", "Krok")).isEqualTo(UNCHANGED);
		assertThat(room.choose("bob", BLUE)).isEqualTo(REFUSED);
	}

	@Test
	void confirmingNeedsACharacterAndChangingItCancelsTheConfirmation() {
		join("anna", "bob");

		assertThat(room.ready("anna", true)).isEqualTo(CHANGED);
		assertThat(room.ready("anna", true)).isEqualTo(UNCHANGED);
		assertThat(room.ready("anna", false)).isEqualTo(CHANGED);
		ready("bob");
		room.choose("bob", "Fizz");
		assertThat(confirmations()).containsExactly(false, false);
		room.choose("bob", null);
		assertThat(room.ready("bob", true)).isEqualTo(REFUSED);
	}

	@Test
	void theGameCanStartWhenALadybugIsHeldAndEveryPlayerIsReady() {
		join("anna", "bob");
		ready("anna");
		assertThat(room.canStart()).isFalse();

		ready("bob");

		assertThat(room.canStart()).isTrue();
		assertThat(room.canLaunch("anna")).isTrue();
		assertThat(room.canLaunch("bob")).isFalse();
	}

	@Test
	void theGameCanStartWithMonstersOnlyAndTheComputerTakesTheLadybug() {
		join("anna");
		room.choose("anna", "Krok");
		ready("anna");

		assertThat(room.canLaunch("anna")).isTrue();
		room.launch();

		assertThat(computed()).containsExactly(true);
		assertThat(room.mustStop()).isFalse();
	}

	@Test
	void theGameNeedsAtLeastOneSeatedPlayer() {
		join("anna");
		room.choose("anna", null);

		assertThat(room.canStart()).isFalse();
	}

	@Test
	void aLadybugNoLongerInPlayIsGivenBackWithItsConfirmation() {
		join("anna", "bob");
		ladybugCount(3);
		room.choose("bob", "Pickle");
		ready("bob");
		room.expect("anna", 6);

		ladybugCount(1);

		assertThat(seats()).containsExactly(BLUE, "Krok");
		assertThat(confirmations()).containsExactly(false, false);
		assertThat(room.expectedPlayers()).isEqualTo(4);
	}

	@Test
	void atTheLaunchTheComputerTakesTheLadybugsNobodyHolds() {
		join("anna");
		ladybugCount(2);
		ready("anna");

		room.launch();

		assertThat(room.isInGame()).isTrue();
		assertThat(room.canStart()).isFalse();
		assertThat(computed()).containsExactly(false, true);
	}

	@Test
	void duringAGameNothingChanges() {
		join("anna");
		ready("anna");
		room.launch();
		join("bob");

		assertThat(seats()).containsExactly(BLUE, null);
		assertThat(room.choose("anna", "Krok")).isEqualTo(REFUSED);
		assertThat(room.ready("anna", false)).isEqualTo(REFUSED);
		assertThat(room.expect("anna", 2)).isFalse();
	}

	@Test
	void theGameMustStopWhenTheLastHumanLadybugLeaves() {
		join("anna", "bob", "carl");
		ladybugCount(2);
		room.choose("carl", "Krok");
		ready("anna", "bob", "carl");
		room.launch();

		room.leave("anna");
		assertThat(computed()).containsExactly(true, false);
		assertThat(room.mustStop()).isFalse();
		room.leave("bob");

		assertThat(room.mustStop()).isTrue();
	}

	@Test
	void theGameMustStopWhenTheLastHumanGhostLeaves() {
		join("anna", "bob");
		ready("anna", "bob");
		room.launch();
		assertThat(room.heldGhosts()).containsExactly("Krok");

		room.leave("bob");

		assertThat(room.mustStop()).isTrue();
	}

	@Test
	void aSideWithoutPlayersAtTheLaunchNeverStopsTheGame() {
		join("anna", "watcher");
		room.choose("watcher", null);
		ready("anna");
		room.launch();

		room.leave("watcher");

		assertThat(room.mustStop()).isFalse();
	}

	@Test
	void afterTheGameEveryoneConfirmsAgainAndTheSeatsAreShared() {
		join("anna");
		ladybugCount(2);
		ready("anna");
		room.launch();
		join("bob");

		room.endGame();

		assertThat(room.isInGame()).isFalse();
		assertThat(room.mustStop()).isFalse();
		assertThat(computed()).containsExactly(false, false);
		assertThat(seats()).containsExactly(BLUE, "Paprika");
		assertThat(confirmations()).containsExactly(false, false);
		verify(ghostsGroup).setAllComputed();
	}
}
