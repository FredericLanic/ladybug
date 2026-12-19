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

import static com.kycox.game.engine.model.GhostTakeoverWatch.Kind.RETURNED;
import static com.kycox.game.engine.model.GhostTakeoverWatch.Kind.TAKEN_OVER;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** La détection des fantômes repris par l'ordinateur, puis rendus à leur joueur. */
class GhostTakeoverWatchTest {
	private static final List<String> HUMANS = List.of("Krok", "Fizz");

	private final Set<String> takenOver = new HashSet<>();
	private final GhostTakeoverWatch watch = new GhostTakeoverWatch(takenOver::contains);

	@Test
	void nothingChangesWhileNoGhostIsTakenOver() {
		assertThat(watch.changes(HUMANS)).isEmpty();
	}

	@Test
	void aGhostTakenOverIsReportedOnce() {
		takenOver.add("Krok");

		assertThat(watch.changes(HUMANS)).containsExactly(change("Krok", TAKEN_OVER));
		assertThat(watch.changes(HUMANS)).isEmpty();
	}

	@Test
	void aGhostGivenBackToItsPlayerIsReportedOnce() {
		takenOver.add("Krok");
		watch.changes(HUMANS);
		takenOver.remove("Krok");

		assertThat(watch.changes(HUMANS)).containsExactly(change("Krok", RETURNED));
		assertThat(watch.changes(HUMANS)).isEmpty();
	}

	@Test
	void changesFollowTheOrderOfTheWatchedGhosts() {
		takenOver.addAll(HUMANS);

		assertThat(watch.changes(List.of("Fizz", "Krok"))).containsExactly(change("Fizz", TAKEN_OVER),
		        change("Krok", TAKEN_OVER));
	}

	@Test
	void aGhostNoLongerWatchedIsNotReported() {
		takenOver.add("Krok");
		watch.changes(HUMANS);
		takenOver.remove("Krok");

		assertThat(watch.changes(List.of("Fizz"))).isEmpty();
		assertThat(watch.changes(HUMANS)).containsExactly(change("Krok", RETURNED));
	}

	@Test
	void afterAResetAGhostStillTakenOverIsReportedAgain() {
		takenOver.add("Krok");
		watch.changes(HUMANS);

		watch.reset();

		assertThat(watch.changes(HUMANS)).containsExactly(change("Krok", TAKEN_OVER));
	}

	private static GhostTakeoverWatch.Change change(String ghost, GhostTakeoverWatch.Kind kind) {
		return new GhostTakeoverWatch.Change(ghost, kind);
	}
}
