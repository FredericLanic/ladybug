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
package com.kycox.game.testutil;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.EnumSet;

import com.kycox.game.maze.Border;
import com.kycox.game.maze.LevelStructure;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.tools.Position;

/** Petits labyrinthes dessinés à la main pour les tests. */
public final class TextMazes {
	/** Le contenu d'une case avec une gomme, comme dans les fichiers de niveau. */
	private static final int POINT = 16;
	/** Le contenu d'une case avec une méga-gomme. */
	private static final int MEGA_POINT = 32;

	private TextMazes() {
	}

	/**
	 * Un labyrinthe dessiné : '.' est une case libre, 'o' une case avec une gomme,
	 * 'O' une case avec une méga-gomme, '#' un mur. Une case a une bordure vers un
	 * mur ou vers l'extérieur ; un mur est fermé de partout.
	 */
	public static Maze of(String... rows) {
		var height = rows.length;
		var width = rows[0].length();
		var blocks = new ArrayList<ScreenBlock>();
		for (var y = 0; y < height; y++) {
			for (var x = 0; x < width; x++) {
				var borders = EnumSet.noneOf(Border.class);
				var symbol = rows[y].charAt(x);
				if (symbol == '#') {
					borders.addAll(EnumSet.allOf(Border.class));
				} else {
					addIfClosed(borders, Border.LEFT, rows, x - 1, y);
					addIfClosed(borders, Border.RIGHT, rows, x + 1, y);
					addIfClosed(borders, Border.UP, rows, x, y - 1);
					addIfClosed(borders, Border.DOWN, rows, x, y + 1);
				}
				var content = symbol == 'o' ? POINT : symbol == 'O' ? MEGA_POINT : 0;
				var block = new ScreenBlock(content, borders);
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
		when(maze.getScreenBlock(any(Position.class))).thenAnswer(call -> {
			Position cell = call.getArgument(0);
			return blocks.get(cell.x() + cell.y() * width);
		});
		return maze;
	}

	/** Un tunnel à sens unique : de la case d'entrée vers la case de sortie. */
	public static void tunnel(Maze maze, Position entry, Position exit) {
		maze.getScreenBlocks().stream().filter(b -> b.getCoordinate().equals(entry))
		        .forEach(b -> b.addTeleportation(exit));
	}

	private static void addIfClosed(EnumSet<Border> borders, Border border, String[] rows, int x, int y) {
		if (y < 0 || y >= rows.length || x < 0 || x >= rows[0].length() || rows[y].charAt(x) == '#') {
			borders.add(border);
		}
	}
}
