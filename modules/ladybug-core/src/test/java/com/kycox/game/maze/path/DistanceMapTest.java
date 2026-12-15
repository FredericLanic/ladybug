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
package com.kycox.game.maze.path;

import static org.assertj.core.api.Assertions.assertThat;


import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.testutil.TextMazes;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * La carte des distances : sur de petits labyrinthes dessinés à la main, puis
 * comparée à un parcours indépendant sur tous les niveaux du jeu.
 */
class DistanceMapTest {

	@Test
	@DisplayName("dans un couloir, la distance est le nombre de cases à parcourir")
	void inACorridorTheDistanceIsTheNumberOfSteps() {
		var map = DistanceMap.from(new Position(0, 0), TextMazes.of("....."), false);

		assertThat(map.distanceTo(new Position(0, 0))).isZero();
		assertThat(map.distanceTo(new Position(3, 0))).isEqualTo(3);
		assertThat(map.isReachable(new Position(4, 0))).isTrue();
	}

	@Test
	@DisplayName("un mur oblige à contourner : la distance compte le détour")
	void aWallForcesADetour() {
		var map = DistanceMap.from(new Position(0, 0), TextMazes.of(
		        "...",
		        ".#.",
		        "..."), false);

		assertThat(map.distanceTo(new Position(2, 2))).isEqualTo(4);
		assertThat(map.distanceTo(new Position(1, 0))).isEqualTo(1);
	}

	@Test
	@DisplayName("une zone fermée n'est pas atteignable, un mur non plus")
	void aClosedZoneIsUnreachable() {
		var map = DistanceMap.from(new Position(0, 0), TextMazes.of(
		        ".#.",
		        ".#.",
		        ".#."), false);

		assertThat(map.isReachable(new Position(2, 1))).isFalse();
		assertThat(map.distanceTo(new Position(2, 1))).isEqualTo(DistanceMap.UNREACHABLE);
		assertThat(map.isReachable(new Position(1, 1))).isFalse();
		assertThat(map.isReachable(new Position(0, 2))).isTrue();
	}

	@Test
	@DisplayName("hors du labyrinthe, aucune case n'est atteignable et la question n'échoue pas")
	void outsideTheMazeNothingIsReachable() {
		var maze = TextMazes.of("...");

		var fromOutside = DistanceMap.from(new Position(5, 5), maze, false);
		var fromInside = DistanceMap.from(new Position(0, 0), maze, false);

		assertThat(fromOutside.isReachable(new Position(0, 0))).isFalse();
		assertThat(fromInside.distanceTo(new Position(-1, 0))).isEqualTo(DistanceMap.UNREACHABLE);
		assertThat(fromInside.distanceTo(new Position(0, 3))).isEqualTo(DistanceMap.UNREACHABLE);
		assertThat(fromInside.distanceTo(new Position(3, 0))).isEqualTo(DistanceMap.UNREACHABLE);
	}

	@Test
	@DisplayName("un tunnel est un raccourci d'un pas, de l'entrée vers la sortie, si on le demande")
	void aTunnelIsAOneStepShortcutWhenAsked() {
		var maze = TextMazes.of(".......");
		TextMazes.tunnel(maze, new Position(1, 0), new Position(6, 0));

		var without = DistanceMap.from(new Position(0, 0), maze, false);
		var with = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(without.distanceTo(new Position(6, 0))).isEqualTo(6);
		assertThat(with.distanceTo(new Position(6, 0))).isEqualTo(2);
		assertThat(with.distanceTo(new Position(5, 0))).isEqualTo(3);
	}

	@Test
	@DisplayName("un tunnel ne se prend que dans un sens : de la sortie, on ne revient pas par lui")
	void aTunnelIsOneWay() {
		var maze = TextMazes.of(".......");
		TextMazes.tunnel(maze, new Position(1, 0), new Position(6, 0));

		var fromExit = DistanceMap.from(new Position(6, 0), maze, true);

		assertThat(fromExit.distanceTo(new Position(1, 0))).isEqualTo(5);
	}

	@Test
	@DisplayName("un tunnel dont la sortie est hors du labyrinthe est ignoré")
	void aTunnelLeadingOutsideIsIgnored() {
		var maze = TextMazes.of("...");
		TextMazes.tunnel(maze, new Position(0, 0), new Position(9, 9));

		var map = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(map.distanceTo(new Position(2, 0))).isEqualTo(2);
	}

	@Test
	@DisplayName("le premier pas vers le départ suit le couloir ; sur le départ, hors du labyrinthe ou en zone fermée, il est nul")
	void theFirstStepTowardTheStart() {
		var map = DistanceMap.from(new Position(0, 0), TextMazes.of(
		        "..#.",
		        "..#."), false);

		assertThat(map.directionTowardStart(new Position(1, 0))).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(map.directionTowardStart(new Position(0, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(map.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(map.directionTowardStart(new Position(0, 0))).isEqualTo(GameMainConstants.POINT_ZERO);
		assertThat(map.directionTowardStart(new Position(3, 0))).isEqualTo(GameMainConstants.POINT_ZERO);
		assertThat(map.directionTowardStart(new Position(9, 9))).isEqualTo(GameMainConstants.POINT_ZERO);
	}

	@Test
	@DisplayName("le premier pas vers le départ : à égalité, haut avant gauche, gauche avant droite, droite avant bas")
	void theFirstStepFollowsTheFixedOrderOnTies() {
		// la case (1,1) est à deux pas du départ (0,0) par le haut ou par la gauche
		var fromTopLeft = DistanceMap.from(new Position(0, 0), TextMazes.of("...", "...", "..."), false);
		var fromBottomRight = DistanceMap.from(new Position(2, 2), TextMazes.of("...", "...", "..."), false);
		var fromTopRight = DistanceMap.from(new Position(2, 0), TextMazes.of("...", "...", "..."), false);
		var fromBottomLeft = DistanceMap.from(new Position(0, 2), TextMazes.of("...", "...", "..."), false);

		assertThat(fromTopLeft.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(fromBottomRight.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_RIGHT);
		assertThat(DistanceMap.from(new Position(1, 2), TextMazes.of("...", "...", "..."), false)
		        .directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(fromTopRight.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(fromBottomLeft.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(fromBottomLeft.directionTowardStart(new Position(2, 2))).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(fromTopRight.directionTowardStart(new Position(0, 2))).isEqualTo(GameMainConstants.POINT_UP);
	}

	@Test
	@DisplayName("le premier pas vers le départ : droite avant bas, et rien pour une case atteinte seulement par un tunnel")
	void theFirstStepRightBeforeDownAndNothingThroughATunnel() {
		var maze = TextMazes.of(".....");
		TextMazes.tunnel(maze, new Position(0, 0), new Position(4, 0));
		var map = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(map.distanceTo(new Position(4, 0))).isEqualTo(1);
		assertThat(map.directionTowardStart(new Position(4, 0))).isEqualTo(GameMainConstants.POINT_ZERO);
		assertThat(DistanceMap.from(new Position(0, 0), TextMazes.of(".", "."), false)
		        .directionTowardStart(new Position(0, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(DistanceMap.from(new Position(2, 0), TextMazes.of("..."), false)
		        .directionTowardStart(new Position(0, 0))).isEqualTo(GameMainConstants.POINT_RIGHT);
	}

	@Test
	@DisplayName("nearest : la case la plus proche qui convient, à égale distance la première du labyrinthe, jamais le départ")
	void nearestFindsTheClosestMatchingCell() {
		var map = DistanceMap.from(new Position(2, 0), TextMazes.of("....."), false);

		assertThat(map.nearest(cell -> cell.x() != 2)).contains(new Position(1, 0));
		assertThat(map.nearest(cell -> cell.x() == 4)).contains(new Position(4, 0));
		assertThat(map.nearest(cell -> cell.x() == 2)).isEmpty();
		assertThat(map.nearest(cell -> false)).isEmpty();
	}

	@Test
	@DisplayName("nearest ignore les cases inatteignables")
	void nearestIgnoresUnreachableCells() {
		var map = DistanceMap.from(new Position(0, 0), TextMazes.of(
		        ".#.",
		        ".#."), false);

		assertThat(map.nearest(cell -> cell.x() == 2)).isEmpty();
	}

	@Test
	@DisplayName("firstStepTo : le premier pas du départ vers la cible, en contournant les murs")
	void firstStepToFollowsAShortestPath() {
		var map = DistanceMap.from(new Position(0, 0), TextMazes.of(
		        "..#",
		        ".##",
		        "..."), false);

		assertThat(map.firstStepTo(new Position(2, 2))).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(map.firstStepTo(new Position(1, 0))).isEqualTo(GameMainConstants.POINT_RIGHT);
		assertThat(map.firstStepTo(new Position(0, 0))).isEqualTo(GameMainConstants.POINT_ZERO);
		assertThat(map.firstStepTo(new Position(9, 9))).isEqualTo(GameMainConstants.POINT_ZERO);
	}

	@Test
	@DisplayName("firstStepTo : à égale distance, l'ordre fixe haut, gauche, droite, bas")
	void firstStepToFollowsTheFixedOrder() {
		var map = DistanceMap.from(new Position(0, 0), TextMazes.of(
		        "...",
		        "...",
		        "..."), false);

		assertThat(map.firstStepTo(new Position(2, 2))).isEqualTo(GameMainConstants.POINT_RIGHT);
		assertThat(map.firstStepTo(new Position(0, 2))).isEqualTo(GameMainConstants.POINT_DOWN);
	}

	@Test
	@DisplayName("firstStepTo : une cible derrière un tunnel se rejoint par le chemin qui mène au tunnel")
	void firstStepToReachesATargetBehindATunnel() {
		var maze = TextMazes.of(".......");
		TextMazes.tunnel(maze, new Position(1, 0), new Position(6, 0));
		var map = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(map.firstStepTo(new Position(5, 0))).isEqualTo(GameMainConstants.POINT_RIGHT);
	}

	@Test
	@DisplayName("firstStepTo : si le premier pas est un tunnel, pas de direction")
	void firstStepToIsNothingWhenTheFirstStepIsATunnel() {
		var maze = TextMazes.of(".......");
		TextMazes.tunnel(maze, new Position(0, 0), new Position(6, 0));
		var map = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(map.firstStepTo(new Position(6, 0))).isEqualTo(GameMainConstants.POINT_ZERO);
	}

	@Test
	@DisplayName("firstStepTo : sur les 8 niveaux, le premier pas mène toujours une case plus près de la cible")
	void firstStepToGetsCloserOnEveryLevel() {
		for (var number = 1; number <= 8; number++) {
			var level = LevelFixtures.level(number);
			var maze = LevelFixtures.mazeOf(level);
			var start = level.getInitLadybugBlockPos();
			var map = DistanceMap.from(start, maze, false);
			for (var block : maze.getScreenBlocks()) {
				var target = block.getCoordinate();
				if (map.distanceTo(target) <= 0) {
					continue;
				}
				var step = map.firstStepTo(target);
				var next = start.translate(step.x(), step.y());
				var back = DistanceMap.from(target, maze, false);
				assertThat(back.distanceTo(next)).as("niveau %d, de %s vers %s", number, start, target)
				        .isEqualTo(back.distanceTo(start) - 1);
			}
		}
	}

	@Test
	@DisplayName("sur chaque niveau du jeu, les distances sont celles du parcours indépendant des tests")
	void distancesMatchTheIndependentSearchOnEveryLevel() {
		for (var level : LevelFixtures.activeLevels()) {
			var maze = LevelFixtures.mazeOf(level);
			var cells = maze.getScreenBlocks().stream().map(ScreenBlock::getCoordinate).toList();
			for (var i = 0; i < cells.size(); i += 7) {
				var start = cells.get(i);
				var expected = LevelFixtures.distancesFrom(start, maze);
				var map = DistanceMap.from(start, maze, false);
				for (var cell : cells) {
					assertThat(map.distanceTo(cell)).as("%s : de %s à %s", LevelFixtures.nameOf(level), start, cell)
					        .isEqualTo(expected.getOrDefault(cell, DistanceMap.UNREACHABLE));
				}
			}
		}
	}

	@Test
	@DisplayName("sur chaque niveau du jeu, un tunnel ne rallonge jamais un chemin")
	void tunnelsNeverLengthenAPath() {
		for (var level : LevelFixtures.activeLevels()) {
			var maze = LevelFixtures.mazeOf(level);
			List<Position> cells = maze.getScreenBlocks().stream().map(ScreenBlock::getCoordinate).toList();
			for (var i = 0; i < cells.size(); i += 11) {
				var start = cells.get(i);
				var without = DistanceMap.from(start, maze, false);
				var with = DistanceMap.from(start, maze, true);
				for (var cell : cells) {
					if (without.isReachable(cell)) {
						assertThat(with.distanceTo(cell)).as("%s : de %s à %s", LevelFixtures.nameOf(level), start, cell)
						        .isLessThanOrEqualTo(without.distanceTo(cell));
					}
				}
			}
		}
	}
}
