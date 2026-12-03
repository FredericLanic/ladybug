package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class ReachabilityCheckerTest {
	/** Grille 5×3 : un mur au milieu, qui coupe la grille en deux si on le complète. */
	private static final Set<Position> MIDDLE_WALL = Set.of(new Position(2, 0), new Position(2, 1));

	@Test
	void reachesEveryFreeCellAroundAnObstacle() {
		var checker = new ReachabilityChecker(5, 3, Map.of());

		var reachable = checker.reachableFrom(new Position(0, 0), MIDDLE_WALL::contains);

		assertThat(reachable).hasSize(13).contains(new Position(4, 0)).doesNotContainAnyElementsOf(MIDDLE_WALL);
	}

	@Test
	void fullWallCutsTheGridInTwo() {
		var checker = new ReachabilityChecker(5, 3, Map.of());
		Set<Position> fullWall = Set.of(new Position(2, 0), new Position(2, 1), new Position(2, 2));

		assertThat(checker.allReachable(new Position(0, 0), List.of(new Position(4, 1)), fullWall::contains)).isFalse();
		assertThat(checker.allReachable(new Position(0, 0), List.of(new Position(1, 1)), fullWall::contains)).isTrue();
	}

	@Test
	void teleporterLinksTwoSeparatedAreas() {
		var checker = new ReachabilityChecker(5, 3, Map.of(new Position(1, 1), new Position(3, 1)));
		Set<Position> fullWall = Set.of(new Position(2, 0), new Position(2, 1), new Position(2, 2));

		assertThat(checker.allReachable(new Position(0, 0), List.of(new Position(4, 1)), fullWall::contains)).isTrue();
	}

	@Test
	void startingOnAWallOrOutsideReachesNothing() {
		var checker = new ReachabilityChecker(5, 3, Map.of());

		assertThat(checker.reachableFrom(new Position(2, 0), MIDDLE_WALL::contains)).isEmpty();
		assertThat(checker.reachableFrom(new Position(9, 9), p -> false)).isEmpty();
	}
}
