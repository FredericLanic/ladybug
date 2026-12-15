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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.maze.Border;
import com.kycox.game.maze.LevelStructure;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * La carte des distances : sur de petits labyrinthes dessinés à la main, puis
 * comparée à un parcours indépendant sur tous les niveaux du jeu.
 */
class DistanceMapTest {
	/**
	 * Un labyrinthe dessiné : '.' est une case libre, '#' un mur. Une case a une
	 * bordure vers un mur ou vers l'extérieur ; un mur est fermé de partout.
	 */
	private static Maze mazeOf(String... rows) {
		var height = rows.length;
		var width = rows[0].length();
		var blocks = new ArrayList<ScreenBlock>();
		for (var y = 0; y < height; y++) {
			for (var x = 0; x < width; x++) {
				var borders = EnumSet.noneOf(Border.class);
				if (rows[y].charAt(x) == '#') {
					borders.addAll(EnumSet.allOf(Border.class));
				} else {
					addIfClosed(borders, Border.LEFT, rows, x - 1, y);
					addIfClosed(borders, Border.RIGHT, rows, x + 1, y);
					addIfClosed(borders, Border.UP, rows, x, y - 1);
					addIfClosed(borders, Border.DOWN, rows, x, y + 1);
				}
				var block = new ScreenBlock(0, borders);
				block.setCoordinate(new Position(x, y));
				blocks.add(block);
			}
		}
		var maze = mock(Maze.class);
		var level = mock(LevelStructure.class);
		when(level.getNbrBlocksByLine()).thenReturn(width);
		when(maze.getCurrentLevel()).thenReturn(level);
		when(maze.getNbrLines()).thenReturn(height);
		when(maze.getScreenBlocks()).thenReturn(blocks);
		return maze;
	}

	private static void addIfClosed(EnumSet<Border> borders, Border border, String[] rows, int x, int y) {
		if (y < 0 || y >= rows.length || x < 0 || x >= rows[0].length() || rows[y].charAt(x) == '#') {
			borders.add(border);
		}
	}

	private static void tunnel(Maze maze, Position entry, Position exit) {
		maze.getScreenBlocks().stream().filter(b -> b.getCoordinate().equals(entry))
		        .forEach(b -> b.addTeleportation(exit));
	}

	@Test
	@DisplayName("dans un couloir, la distance est le nombre de cases à parcourir")
	void inACorridorTheDistanceIsTheNumberOfSteps() {
		var map = DistanceMap.from(new Position(0, 0), mazeOf("....."), false);

		assertThat(map.distanceTo(new Position(0, 0))).isZero();
		assertThat(map.distanceTo(new Position(3, 0))).isEqualTo(3);
		assertThat(map.isReachable(new Position(4, 0))).isTrue();
	}

	@Test
	@DisplayName("un mur oblige à contourner : la distance compte le détour")
	void aWallForcesADetour() {
		var map = DistanceMap.from(new Position(0, 0), mazeOf(
		        "...",
		        ".#.",
		        "..."), false);

		assertThat(map.distanceTo(new Position(2, 2))).isEqualTo(4);
		assertThat(map.distanceTo(new Position(1, 0))).isEqualTo(1);
	}

	@Test
	@DisplayName("une zone fermée n'est pas atteignable, un mur non plus")
	void aClosedZoneIsUnreachable() {
		var map = DistanceMap.from(new Position(0, 0), mazeOf(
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
		var maze = mazeOf("...");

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
		var maze = mazeOf(".......");
		tunnel(maze, new Position(1, 0), new Position(6, 0));

		var without = DistanceMap.from(new Position(0, 0), maze, false);
		var with = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(without.distanceTo(new Position(6, 0))).isEqualTo(6);
		assertThat(with.distanceTo(new Position(6, 0))).isEqualTo(2);
		assertThat(with.distanceTo(new Position(5, 0))).isEqualTo(3);
	}

	@Test
	@DisplayName("un tunnel ne se prend que dans un sens : de la sortie, on ne revient pas par lui")
	void aTunnelIsOneWay() {
		var maze = mazeOf(".......");
		tunnel(maze, new Position(1, 0), new Position(6, 0));

		var fromExit = DistanceMap.from(new Position(6, 0), maze, true);

		assertThat(fromExit.distanceTo(new Position(1, 0))).isEqualTo(5);
	}

	@Test
	@DisplayName("un tunnel dont la sortie est hors du labyrinthe est ignoré")
	void aTunnelLeadingOutsideIsIgnored() {
		var maze = mazeOf("...");
		tunnel(maze, new Position(0, 0), new Position(9, 9));

		var map = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(map.distanceTo(new Position(2, 0))).isEqualTo(2);
	}

	@Test
	@DisplayName("le premier pas vers le départ suit le couloir ; sur le départ, hors du labyrinthe ou en zone fermée, il est nul")
	void theFirstStepTowardTheStart() {
		var map = DistanceMap.from(new Position(0, 0), mazeOf(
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
		var fromTopLeft = DistanceMap.from(new Position(0, 0), mazeOf("...", "...", "..."), false);
		var fromBottomRight = DistanceMap.from(new Position(2, 2), mazeOf("...", "...", "..."), false);
		var fromTopRight = DistanceMap.from(new Position(2, 0), mazeOf("...", "...", "..."), false);
		var fromBottomLeft = DistanceMap.from(new Position(0, 2), mazeOf("...", "...", "..."), false);

		assertThat(fromTopLeft.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(fromBottomRight.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_RIGHT);
		assertThat(DistanceMap.from(new Position(1, 2), mazeOf("...", "...", "..."), false)
		        .directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(fromTopRight.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(fromBottomLeft.directionTowardStart(new Position(1, 1))).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(fromBottomLeft.directionTowardStart(new Position(2, 2))).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(fromTopRight.directionTowardStart(new Position(0, 2))).isEqualTo(GameMainConstants.POINT_UP);
	}

	@Test
	@DisplayName("le premier pas vers le départ : droite avant bas, et rien pour une case atteinte seulement par un tunnel")
	void theFirstStepRightBeforeDownAndNothingThroughATunnel() {
		var maze = mazeOf(".....");
		tunnel(maze, new Position(0, 0), new Position(4, 0));
		var map = DistanceMap.from(new Position(0, 0), maze, true);

		assertThat(map.distanceTo(new Position(4, 0))).isEqualTo(1);
		assertThat(map.directionTowardStart(new Position(4, 0))).isEqualTo(GameMainConstants.POINT_ZERO);
		assertThat(DistanceMap.from(new Position(0, 0), mazeOf(".", "."), false)
		        .directionTowardStart(new Position(0, 1))).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(DistanceMap.from(new Position(2, 0), mazeOf("..."), false)
		        .directionTowardStart(new Position(0, 0))).isEqualTo(GameMainConstants.POINT_RIGHT);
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
