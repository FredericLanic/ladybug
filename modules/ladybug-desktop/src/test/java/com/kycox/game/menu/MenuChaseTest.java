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
package com.kycox.game.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;

import com.kycox.game.menu.ChaseFigure.Heading;
import com.kycox.game.menu.ChaseFigure.Role;

/** La poursuite du menu : où sont les personnages, à quel instant. */
class MenuChaseTest {
	private static final int WIDTH = 1000;
	private static final long OUT_START = 0;
	private static final long PAUSE = 6_500;
	private static final long BACK_START = 7_000;
	private static final long SECOND_PAUSE = 13_500;

	/** Un hasard qui répond selon l'étendue demandée : 32 pour l'écart entre fantômes, 16 pour l'avance. */
	private static RandomGenerator random(IntUnaryOperator answer) {
		return new RandomGenerator() {
			@Override
			public long nextLong() {
				throw new UnsupportedOperationException("seuls des entiers bornés sont tirés");
			}

			@Override
			public int nextInt(int bound) {
				return answer.applyAsInt(bound);
			}
		};
	}

	/** Tous les écarts au plus petit, toutes les avances à -8 : les fantômes à 64 pixels l'un de l'autre. */
	private static MenuChase minimal() {
		return new MenuChase(random(bound -> 0));
	}

	@Test
	void theOutwardRunStartsWithFourGhostsThenLadybugFacingRight() {
		var figures = minimal().figures(OUT_START, WIDTH);

		assertThat(figures).extracting(ChaseFigure::role).containsExactly(Role.GHOST, Role.GHOST, Role.GHOST,
		        Role.GHOST, Role.LADYBUG);
		assertThat(figures).extracting(ChaseFigure::heading).containsOnly(Heading.RIGHT);
		assertThat(figures).extracting(ChaseFigure::rank).containsExactly(0, 1, 2, 3, 4);
	}

	@Test
	void everyoneIsOutOfSightWhenTheRunStartsAndEntersFromTheLeft() {
		var start = minimal().figures(OUT_START, WIDTH);
		var later = minimal().figures(1_000, WIDTH);

		assertThat(start).allSatisfy(figure -> assertThat(figure.x() + MenuChase.FIGURE_SIZE).isNotPositive());
		assertThat(later.get(0).x()).isGreaterThan(start.get(0).x());
	}

	@Test
	void ladybugIsInFrontOfTheGhostsThatChaseHer() {
		var figures = minimal().figures(3_000, WIDTH);

		var ghostsXs = figures.stream().limit(MenuChase.GHOST_COUNT).map(ChaseFigure::x).toList();
		assertThat(ghostsXs).isSorted();
		assertThat(figures.get(MenuChase.GHOST_COUNT).x()).isGreaterThan(ghostsXs.get(MenuChase.GHOST_COUNT - 1));
	}

	@Test
	void withNoRandomExtraTheGhostsAreSixtyFourPixelsApartAndLadybugOneHundredTwelveAfterTheLastOne() {
		var figures = minimal().figures(3_000, WIDTH);

		assertThat(figures.get(1).x() - figures.get(0).x()).isEqualTo(64);
		assertThat(figures.get(2).x() - figures.get(1).x()).isEqualTo(64);
		assertThat(figures.get(3).x() - figures.get(2).x()).isEqualTo(64);
		assertThat(figures.get(4).x() - figures.get(3).x()).isEqualTo(112);
	}

	@Test
	void theRandomExtraGapAddsUpToThirtyOnePixelsBetweenGhostsButNeverBeforeLadybug() {
		var widest = new MenuChase(random(bound -> bound == MenuChase.MAX_GAP_EXTRA + 1 ? bound - 1 : 0));
		var figures = widest.figures(3_000, WIDTH);

		assertThat(figures.get(1).x() - figures.get(0).x()).isEqualTo(64 + 31);
		assertThat(figures.get(3).x() - figures.get(2).x()).isEqualTo(64 + 31);
		assertThat(figures.get(4).x() - figures.get(3).x()).isEqualTo(112);
	}

	@Test
	void thePauseAfterTheOutwardRunIsEmpty() {
		assertThat(minimal().figures(PAUSE, WIDTH)).isEmpty();
	}

	@Test
	void theReturnRunHasScaredGhostsFleeingLeftFromLadybug() {
		var figures = minimal().figures(BACK_START, WIDTH);

		assertThat(figures).extracting(ChaseFigure::role).containsExactly(Role.SCARED_GHOST, Role.SCARED_GHOST,
		        Role.SCARED_GHOST, Role.SCARED_GHOST, Role.LADYBUG);
		assertThat(figures).extracting(ChaseFigure::heading).containsOnly(Heading.LEFT);
		assertThat(figures.get(0).x()).isGreaterThanOrEqualTo(WIDTH - MenuChase.MAX_DRIFT);
	}

	@Test
	void theReturnRunMovesLeftAsTimePasses() {
		var chase = minimal();

		assertThat(chase.figures(9_000, WIDTH).get(0).x()).isGreaterThan(chase.figures(11_000, WIDTH).get(0).x());
	}

	@Test
	void theSecondPauseIsEmptyAndTheNextCycleStartsAgain() {
		var chase = minimal();

		assertThat(chase.figures(SECOND_PAUSE, WIDTH)).isEmpty();
		assertThat(chase.figures(MenuChase.CYCLE_MILLIS, WIDTH)).extracting(ChaseFigure::role).startsWith(Role.GHOST);
	}

	@Test
	void theWidthOfTheScreenSetsHowFarTheyRun() {
		var narrow = minimal().figures(5_000, 400).get(0).x();
		var wide = minimal().figures(5_000, 2_000).get(0).x();

		assertThat(wide).isGreaterThan(narrow);
	}

	@Test
	void ghostsWaveByAtMostSevenPixelsAroundTheirLine() {
		var chase = minimal();
		for (long time = 0; time < 2_400; time += 50) {
			assertThat(chase.figures(time, WIDTH).stream().limit(MenuChase.GHOST_COUNT))
			        .allSatisfy(ghost -> assertThat(ghost.y()).isBetween(8 - 7, 8 + 7));
		}
	}

	@Test
	void neighbouringGhostsAreNotAtTheSameHeightSoAWaveRunsAlongTheQueue() {
		var figures = minimal().figures(300, WIDTH);

		assertThat(figures.get(0).y()).isNotEqualTo(figures.get(1).y());
	}

	@Test
	void ladybugDoesNotWaveAndTheWaveRepeatsEvery1200Milliseconds() {
		var chase = minimal();

		assertThat(chase.figures(100, WIDTH).get(4).y()).isEqualTo(chase.figures(900, WIDTH).get(4).y());
		assertThat(chase.figures(100, WIDTH).get(0).y()).isEqualTo(chase.figures(1_300, WIDTH).get(0).y());
	}

	@Test
	void theMouthOfLadybugGoesThroughFourFramesInThreeHundredTwentyMilliseconds() {
		var chase = minimal();

		assertThat(List.of(0L, 80L, 160L, 240L, 320L, 400L)).extracting(time -> chase.figures(time, WIDTH).get(4)
		        .mouthFrame()).containsExactly(0, 1, 2, 3, 0, 1);
	}

	@Test
	void ghostsHaveNoMouth() {
		assertThat(minimal().figures(250, WIDTH).get(0).mouthFrame()).isZero();
	}

	@Test
	void theGapsAreDrawnAgainForEachTraversalButNotWithinOne() {
		var gap = new int[] { 5 };
		var chase = new MenuChase(random(bound -> bound == MenuChase.MAX_GAP_EXTRA + 1 ? gap[0] : 0));
		var first = chase.figures(1_000, WIDTH).get(1).x() - chase.figures(1_000, WIDTH).get(0).x();
		gap[0] = 20;
		var sameTraversal = chase.figures(2_000, WIDTH);
		var back = chase.figures(BACK_START + 1_000, WIDTH);
		var nextCycle = chase.figures(MenuChase.CYCLE_MILLIS + 1_000, WIDTH);

		assertThat(first).isEqualTo(64 + 5);
		assertThat(sameTraversal.get(1).x() - sameTraversal.get(0).x()).isEqualTo(64 + 5);
		assertThat(back.get(1).x() - back.get(0).x()).isEqualTo(64 + 20);
		assertThat(nextCycle.get(1).x() - nextCycle.get(0).x()).isEqualTo(64 + 20);
	}

	@Test
	void theAdvanceOrLagChangesEachSecondAndIsReachedGradually() {
		var draws = new int[] { 0 };
		// première seconde : tous à -8 ; seconde suivante : le premier fantôme passe à +7
		var chase = new MenuChase(random(bound -> bound == 2 * MenuChase.MAX_DRIFT ? (draws[0]++ == 5 ? 15 : 0) : 0));
		chase.figures(1_000, WIDTH);

		var start = gapBetweenFirstTwo(chase, 2_000);
		var halfWay = gapBetweenFirstTwo(chase, 2_500);
		var end = gapBetweenFirstTwo(chase, 2_999);

		assertThat(start).isEqualTo(64);
		assertThat(halfWay).isBetween(52, 61);
		assertThat(end).isBetween(48, 50);
	}

	private static int gapBetweenFirstTwo(MenuChase chase, long time) {
		var figures = chase.figures(time, WIDTH);
		return figures.get(1).x() - figures.get(0).x();
	}

	@Test
	void theDefaultConstructorDrawsItsOwnRandomness() {
		var figures = new MenuChase().figures(3_000, WIDTH);

		assertThat(figures).hasSize(MenuChase.GHOST_COUNT + 1);
		assertThat(figures.get(1).x() - figures.get(0).x()).isBetween(64 - 15, 64 + 31 + 15);
	}
}
