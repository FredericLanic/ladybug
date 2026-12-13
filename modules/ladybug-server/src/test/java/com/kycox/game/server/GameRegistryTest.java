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
package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.function.IntFunction;

import org.junit.jupiter.api.Test;

/** Les places, la limite et la fermeture des parties (étape S1). */
class GameRegistryTest {
	private final ArrayList<Integer> places = new ArrayList<>();
	private final IntFunction<GameSession> factory = place -> {
		places.add(place);
		return mock(GameSession.class);
	};
	private final GameRegistry games = new GameRegistry(2, factory);

	@Test
	void everyBrowserJoinsTheSameGame() {
		var first = games.joinShared().orElseThrow();
		var second = games.joinShared().orElseThrow();

		assertThat(second).isSameAs(first);
		assertThat(places).containsExactly(1);
	}

	@Test
	void theLastBrowserToLeaveClosesTheGame() {
		var game = games.joinShared().orElseThrow();
		games.joinShared();

		games.quit(game);
		verify(game, never()).close();
		games.quit(game);
		verify(game).close();

		assertThat(games.joinShared().orElseThrow()).isNotSameAs(game);
	}

	@Test
	void theLimitRefusesOneMoreGameUntilAPlaceIsFree() {
		var first = games.open().orElseThrow();
		games.open();

		assertThat(games.open()).isEmpty();

		games.quit(first);

		assertThat(games.open()).isPresent();
		assertThat(places).containsExactly(1, 2, 1);
	}

	@Test
	void aGameThatFailsToOpenTakesNoPlace() {
		var broken = new GameRegistry(1, place -> {
			places.add(place);
			throw new IllegalStateException("XML illisible");
		});

		assertThatThrownBy(broken::open).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(broken::open).isInstanceOf(IllegalStateException.class);
		assertThat(places).containsExactly(1, 1);
	}

	@Test
	void closingTheServerClosesEveryGame() {
		var first = games.open().orElseThrow();
		var second = games.open().orElseThrow();

		games.close();

		verify(first).close();
		verify(second).close();
	}
}
