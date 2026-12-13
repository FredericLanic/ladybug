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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import org.junit.jupiter.api.Test;

/** La partie commune, les places, la limite et la fermeture des parties (étapes S1 et S4). */
class GameRegistryTest {
	private final ArrayList<Integer> places = new ArrayList<>();
	private final IntFunction<GameSession> factory = place -> {
		places.add(place);
		return mock(GameSession.class);
	};
	private final GameRegistry games = new GameRegistry(2, factory);

	@Test
	void theSharedGameIsOpenedOnceOutsideThePlaces() {
		var first = games.shared();

		assertThat(games.shared()).isSameAs(first);
		assertThat(games.open()).isPresent();
		assertThat(games.open()).isPresent();
		assertThat(places).containsExactly(GameRegistry.SHARED_PLACE, 1, 2);
		assertThat(games.codeOf(first)).isNull();
	}

	@Test
	void onlyTheSharedGameIsShared() {
		assertThat(games.isShared(null)).isFalse();

		var common = games.shared();

		assertThat(games.isShared(common)).isTrue();
		assertThat(games.isShared(games.open().orElseThrow())).isFalse();
	}

	@Test
	void theSharedGameStaysOpenWithoutAnyBrowser() {
		var common = games.shared();

		games.quit(common);

		verify(common, never()).close();
		assertThat(games.shared()).isSameAs(common);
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
		var common = games.shared();
		var first = games.open().orElseThrow();
		var second = games.open().orElseThrow();

		games.close();

		verify(common).close();
		verify(first).close();
		verify(second).close();
	}

	@Test
	void aNewGameGetsAFourLetterCodeThatLetsOthersIn() {
		var mine = games.open().orElseThrow();
		var other = games.open().orElseThrow();
		var code = games.codeOf(mine);

		assertThat(code).hasSize(GameRegistry.CODE_LENGTH)
		        .matches("[" + GameRegistry.CODE_LETTERS + "]+");
		assertThat(games.joinFrom(other, " " + code.toLowerCase() + " ")).containsSame(mine);
		verify(other).close();
		assertThat(games.joinFrom(mine, code)).containsSame(mine);
		assertThat(games.joinFrom(mine, "0000")).isEmpty();
	}

	@Test
	void twoGamesNeverShareACode() {
		var proposed = new ArrayDeque<>(List.of("AAAA", "AAAA", "BBBB"));
		var registry = new GameRegistry(2, factory, proposed::poll);

		assertThat(registry.codeOf(registry.open().orElseThrow())).isEqualTo("AAAA");
		assertThat(registry.codeOf(registry.open().orElseThrow())).isEqualTo("BBBB");
	}

	@Test
	void aBrowserAloneCanSwapItsPlaceForANewGame() {
		var alone = games.open().orElseThrow();
		games.open();

		var next = games.openFrom(alone).orElseThrow();

		verify(alone).close();
		assertThat(next).isNotSameAs(alone);
	}

	@Test
	void aBrowserStaysWhereItIsWhenNoPlaceIsFree() {
		var common = games.shared();
		games.open();
		games.open();

		assertThat(games.openFrom(common)).isEmpty();
	}

	@Test
	void leavingGoesBackToTheSharedGameAndFreesThePlace() {
		var common = games.shared();
		var mine = games.openFrom(common).orElseThrow();

		assertThat(games.sharedFrom(mine)).isSameAs(common);
		verify(mine).close();
		assertThat(games.sharedFrom(common)).isSameAs(common);
		verify(common, never()).close();
	}

	@Test
	void quittingAClosedGameAgainDoesNothing() {
		var game = games.open().orElseThrow();

		games.quit(game);
		games.quit(game);

		verify(game).close();
	}
}
