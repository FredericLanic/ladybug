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
package com.kycox.game.body.ghost;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.maze.LevelStructure;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.path.DistanceMap;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * Le demi-tour d'un fantôme de l'ordinateur entre deux cases (tranche 5 des
 * Ladybug multiples) : en chasse, quand la cible est plus proche derrière lui ;
 * effrayé, quand Ladybug est plus proche devant lui ; jamais deux fois de suite
 * entre deux cases.
 *
 * <p>Niveau 1 ; le fantôme est placé au quart du chemin entre deux cases
 * voisines, Ladybug est un mock immobile.</p>
 */
class GhostTurnBackTest {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** 4 pixels par battement. */
	private static final int SPEED_INDEX = 3;
	private static final int QUARTER = BLOCK / 4;

	private Maze maze;
	private Position ladybugBlock;
	private Ladybug ladybug;
	private DistanceMap fromLadybug;

	@BeforeEach
	void setUp() {
		LevelStructure level = LevelFixtures.level(1);
		maze = LevelFixtures.mazeOf(level);
		ladybugBlock = level.getInitLadybugBlockPos();
		ladybug = ladybugAt(ladybugBlock);
		fromLadybug = DistanceMap.from(ladybugBlock, maze, false);
	}

	private static Ladybug ladybugAt(Position block) {
		var mockLadybug = mock(Ladybug.class);
		when(mockLadybug.getPositionBlock()).thenReturn(block);
		when(mockLadybug.getPosition()).thenReturn(Utils.convertBlockPointToGraphicPoint(block));
		when(mockLadybug.isAllowedToDoActions()).thenReturn(true);
		return mockLadybug;
	}

	/** Un fantôme au quart du chemin de {@code from} vers {@code to}, deux cases voisines. */
	private static Ghost ghostBetween(Position from, Position to, GhostStatus status) {
		var direction = new Position(to.x() - from.x(), to.y() - from.y());
		var ghost = Ghosts.named("Fizz");
		var start = Utils.convertBlockPointToGraphicPoint(from);
		ghost.setPosition(new Position(start.x() + direction.x() * QUARTER, start.y() + direction.y() * QUARTER));
		ghost.setDirection(direction);
		ghost.setStatus(status);
		ghost.setSpeedIndex(SPEED_INDEX);
		// Ladybug toujours à portée : pas de tirage aléatoire
		ghost.setMaximumAttackDist(Integer.MAX_VALUE);
		ghost.setTurningBackBetweenCells(true);
		return ghost;
	}

	private int forEachOpenPair(PairCheck check) {
		var checked = 0;
		for (var block : maze.getScreenBlocks()) {
			var from = block.getCoordinate();
			for (var direction : new Position[] { GameMainConstants.POINT_UP, GameMainConstants.POINT_LEFT,
			        GameMainConstants.POINT_RIGHT, GameMainConstants.POINT_DOWN }) {
				var to = from.translate(direction.x(), direction.y());
				if (LevelFixtures.openNeighbours(from, maze).contains(to) && check.run(from, to)) {
					checked++;
				}
			}
		}
		return checked;
	}

	private interface PairCheck {
		/** @return vrai si la paire a servi à vérifier quelque chose */
		boolean run(Position from, Position to);
	}

	private static Position reverse(Position direction) {
		return new Position(-direction.x(), -direction.y());
	}

	@Test
	@DisplayName("En chasse, entre deux cases, le fantôme fait demi-tour si Ladybug est plus proche derrière lui")
	void chasingGhostTurnsBackWhenLadybugIsBehind() {
		var checked = forEachOpenPair((from, to) -> {
			if (!fromLadybug.isReachable(from) || !fromLadybug.isReachable(to)
			        || fromLadybug.distanceTo(from) >= fromLadybug.distanceTo(to)) {
				return false;
			}
			var ghost = ghostBetween(from, to, GhostStatus.NORMAL);
			var heading = ghost.getDirection();

			ghost.moveComputedGhost(ladybug, maze);

			assertThat(ghost.getDirection()).as("de %s vers %s", from, to).isEqualTo(reverse(heading));
			return true;
		});

		assertThat(checked).isPositive();
	}

	@Test
	@DisplayName("En chasse, entre deux cases, le fantôme continue si Ladybug est plus proche devant ou à égale distance")
	void chasingGhostKeepsGoingWhenLadybugIsAheadOrEquidistant() {
		var checked = forEachOpenPair((from, to) -> {
			if (!fromLadybug.isReachable(from) || !fromLadybug.isReachable(to)
			        || fromLadybug.distanceTo(from) < fromLadybug.distanceTo(to)) {
				return false;
			}
			var ghost = ghostBetween(from, to, GhostStatus.NORMAL);
			var heading = ghost.getDirection();

			ghost.moveComputedGhost(ladybug, maze);

			assertThat(ghost.getDirection()).as("de %s vers %s", from, to).isEqualTo(heading);
			return true;
		});

		assertThat(checked).isPositive();
	}

	@Test
	@DisplayName("Effrayé et proche, entre deux cases, le fantôme fait demi-tour si Ladybug est plus proche devant lui")
	void scaredGhostTurnsBackWhenLadybugIsAhead() {
		var checked = forEachOpenPair((from, to) -> {
			if (!fromLadybug.isReachable(from) || !fromLadybug.isReachable(to)
			        || fromLadybug.distanceTo(to) >= fromLadybug.distanceTo(from) || tooFarToBeScared(from)) {
				return false;
			}
			var ghost = ghostBetween(from, to, GhostStatus.SCARED);
			var heading = ghost.getDirection();

			ghost.moveComputedGhost(ladybug, maze);

			assertThat(ghost.getDirection()).as("de %s vers %s", from, to).isEqualTo(reverse(heading));
			return true;
		});

		assertThat(checked).isPositive();
	}

	@Test
	@DisplayName("Effrayé, entre deux cases, le fantôme continue si Ladybug est plus proche derrière lui")
	void scaredGhostKeepsGoingWhenLadybugIsBehind() {
		var checked = forEachOpenPair((from, to) -> {
			if (!fromLadybug.isReachable(from) || !fromLadybug.isReachable(to)
			        || fromLadybug.distanceTo(to) <= fromLadybug.distanceTo(from) || tooFarToBeScared(from)) {
				return false;
			}
			var ghost = ghostBetween(from, to, GhostStatus.SCARED);
			var heading = ghost.getDirection();

			ghost.moveComputedGhost(ladybug, maze);

			assertThat(ghost.getDirection()).as("de %s vers %s", from, to).isEqualTo(heading);
			return true;
		});

		assertThat(checked).isPositive();
	}

	/** Un fantôme effrayé ne fuit Ladybug que si elle est à moins de cinq cases (en ligne droite). */
	private boolean tooFarToBeScared(Position block) {
		return Utils.convertBlockPointToGraphicPoint(ladybugBlock)
		        .distance(Utils.convertBlockPointToGraphicPoint(block)) >= 5.0 * BLOCK;
	}

	@Test
	@DisplayName("Un seul demi-tour entre deux cases, puis de nouveau possible après une case")
	void onlyOneTurnBetweenTwoCells() {
		var pair = firstPairWithLadybugBehind();
		var from = pair[0];
		var to = pair[1];
		var ghost = ghostBetween(from, to, GhostStatus.NORMAL);
		var heading = ghost.getDirection();

		ghost.moveComputedGhost(ladybug, maze);
		assertThat(ghost.getDirection()).isEqualTo(reverse(heading));

		// la cible change : elle est maintenant derrière le nouveau cap, mais le demi-tour a déjà eu lieu
		var again = ladybugAt(to);
		ghost.moveComputedGhost(again, maze);
		assertThat(ghost.getDirection()).as("pas de deuxième demi-tour entre deux cases").isEqualTo(reverse(heading));

		// pile sur une case : un demi-tour est de nouveau permis ensuite
		ghost.setPosition(Utils.convertBlockPointToGraphicPoint(from));
		ghost.moveComputedGhost(ladybug, maze);
		var start = Utils.convertBlockPointToGraphicPoint(from);
		var direction = new Position(to.x() - from.x(), to.y() - from.y());
		ghost.setPosition(new Position(start.x() + direction.x() * QUARTER, start.y() + direction.y() * QUARTER));
		ghost.setDirection(direction);
		ghost.moveComputedGhost(ladybug, maze);
		assertThat(ghost.getDirection()).as("de nouveau un demi-tour").isEqualTo(reverse(direction));
	}

	private Position[] firstPairWithLadybugBehind() {
		for (var block : maze.getScreenBlocks()) {
			var from = block.getCoordinate();
			for (var to : LevelFixtures.openNeighbours(from, maze)) {
				if (fromLadybug.isReachable(from) && fromLadybug.isReachable(to)
				        && fromLadybug.distanceTo(from) < fromLadybug.distanceTo(to)) {
					return new Position[] { from, to };
				}
			}
		}
		throw new IllegalStateException("aucune paire de cases voisines trouvée");
	}

	@Test
	@DisplayName("En solo (demi-tour non permis), le fantôme ne fait jamais demi-tour, en chasse comme effrayé")
	void aGhostNeverTurnsBackWhenItIsNotAllowedTo() {
		var checked = forEachOpenPair((from, to) -> {
			if (!fromLadybug.isReachable(from) || !fromLadybug.isReachable(to) || tooFarToBeScared(from)) {
				return false;
			}
			for (var status : new GhostStatus[] { GhostStatus.NORMAL, GhostStatus.SCARED }) {
				var ghost = ghostBetween(from, to, status);
				ghost.setTurningBackBetweenCells(false);
				var heading = ghost.getDirection();

				ghost.moveComputedGhost(ladybug, maze);

				assertThat(ghost.getDirection()).as("%s de %s vers %s", status, from, to).isEqualTo(heading);
			}
			return true;
		});

		assertThat(checked).isPositive();
	}

	@Test
	@DisplayName("Immobile (direction nulle), le fantôme ne fait pas demi-tour")
	void aStoppedGhostDoesNotTurnBack() {
		var ghost = Ghosts.named("Fizz");
		ghost.setPosition(new Position(Utils.convertBlockPointToGraphicPoint(ladybugBlock).x() + QUARTER,
		        Utils.convertBlockPointToGraphicPoint(ladybugBlock).y()));
		ghost.setDirection(GameMainConstants.POINT_ZERO);
		ghost.setStatus(GhostStatus.NORMAL);
		ghost.setSpeedIndex(SPEED_INDEX);
		ghost.setMaximumAttackDist(Integer.MAX_VALUE);
		ghost.setTurningBackBetweenCells(true);

		ghost.moveComputedGhost(ladybug, maze);

		assertThat(ghost.getDirection()).isEqualTo(GameMainConstants.POINT_ZERO);
	}
}
