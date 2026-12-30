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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * La boucle du jeu (étapes 4.1 et W2a) : un battement toutes les 40 ms, retards
 * rattrapés dans la limite de {@link GameLoop#MAX_CATCH_UP}, et les commandes des
 * autres fils exécutées avant le battement suivant.
 */
class GameLoopTest {
	private static final long MS = 1_000_000L;

	private final GameModel gameModel = mock(GameModel.class);
	private long now;
	private final GameLoop loop = new GameLoop(gameModel, () -> now);

	private void wakeUpAt(long milliseconds) {
		now = milliseconds * MS;
		loop.wakeUp();
	}

	@Test
	void theHostActsBeforeEachBeatIncludingTheCaughtUpOnes() {
		var order = new ArrayList<String>();
		doAnswer(call -> order.add("beat")).when(gameModel).beat();
		var hosted = new GameLoop(gameModel, () -> now, () -> order.add("host"));

		now = 0;
		hosted.wakeUp();
		now = 80 * MS; // battements dus à 40 et 80 ms
		hosted.wakeUp();

		assertThat(order).containsExactly("host", "beat", "host", "beat", "host", "beat");
	}

	@Test
	void theHostActsBeforeTheCommandsOfTheBeat() {
		var order = new ArrayList<String>();
		var hosted = new GameLoop(gameModel, () -> now, () -> order.add("host"));
		hosted.submit(() -> order.add("command"));

		hosted.wakeUp();

		assertThat(order).containsExactly("host", "command");
	}

	@Test
	void theLoopKnowsWhenTheLastBeatWasDueEvenIfItIsPlayedLate() {
		wakeUpAt(0);
		wakeUpAt(95); // battements dus à 40 et 80 ms

		assertThat(loop.lastBeatDueNanos()).isEqualTo(80 * MS);
	}

	@Test
	void afterAVeryLongDelayTheLastBeatIsDueNow() {
		wakeUpAt(0);
		wakeUpAt(10_000);

		assertThat(loop.lastBeatDueNanos()).isEqualTo(10_000 * MS);
	}

	@Test
	void eachCaughtUpBeatKnowsItsOwnDueTime() {
		var dueTimes = new ArrayList<Long>();
		doAnswer(call -> dueTimes.add(loop.lastBeatDueNanos())).when(gameModel).beat();

		wakeUpAt(0);
		wakeUpAt(95); // battements dus à 40 et 80 ms

		assertThat(dueTimes).containsExactly(0L, 40 * MS, 80 * MS);
	}

	@Test
	void theFirstWakeUpPlaysOneBeat() {
		wakeUpAt(0);

		verify(gameModel, times(1)).beat();
	}

	@Test
	void aWakeUpBeforeTheNextBeatPlaysNothing() {
		wakeUpAt(0);
		wakeUpAt(20);

		verify(gameModel, times(1)).beat();
	}

	@Test
	void aLateWakeUpCatchesUpTheMissedBeats() {
		wakeUpAt(0);
		wakeUpAt(120); // battements dus à 40, 80 et 120 ms

		verify(gameModel, times(4)).beat();
	}

	@Test
	void aVeryLongDelayIsCappedSoTheGameDoesNotJump() {
		wakeUpAt(0);
		wakeUpAt(10_000); // retour de mise en veille

		verify(gameModel, times(1 + GameLoop.MAX_CATCH_UP)).beat();
	}

	@Test
	void creatingTheLoopDoesNotBeat() {
		verify(gameModel, never()).beat();
	}

	@Test
	void commandsRunInOrderBeforeTheNextBeat() {
		var events = recordBeats();
		loop.submit(() -> events.add("first"));
		loop.submit(() -> events.add("second"));
		assertThat(events).isEmpty();

		wakeUpAt(0);
		wakeUpAt(40);

		assertThat(events).containsExactly("first", "second", "beat", "beat");
	}

	@Test
	void aFailingCommandStopsNeitherTheNextOnesNorTheGame() {
		var events = recordBeats();
		loop.submit(() -> {
			throw new IllegalStateException("broken command");
		});
		loop.submit(() -> events.add("next"));

		wakeUpAt(0);

		assertThat(events).containsExactly("next", "beat");
	}

	@Test
	void theDefaultClockIsTheSystemOne() {
		new GameLoop(gameModel).wakeUp();

		verify(gameModel, times(1)).beat();
	}

	private List<String> recordBeats() {
		var events = new ArrayList<String>();
		doAnswer(invocation -> events.add("beat")).when(gameModel).beat();
		return events;
	}
}
