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
package com.kycox.game.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Tests de {@link WallStrokes} : le bureau et le web tracent les mêmes murs.
 *
 * <p>{@code walls-web-strokes.txt} a été produit par {@code wallStrokes} de la page web
 * ({@code ladybug-web/src/render/walls.ts}) sur le labyrinthe {@link #MAZE} : tous les traits,
 * doublons compris, dans l'ordre de dessin.</p>
 */
@Tag("functional")
class WallStrokesTest {
	/** Une ligne par rangée ; par case, les lettres des bords, {@code #} pour un mur, {@code .} pour rien. */
	private static final String[] MAZE = {
			"UD L LUD L R LR U",
			"URD R LUR UD LUR URD R",
			"D# R UR . LUR L #",
			"UR# LR LU LU# R# LU UD",
			"L RD U R URD U LR",
			"D URD L RD UD U U"
	};

	@Test
	@DisplayName("les traits sont ceux de la page web, dans le même ordre")
	void sameStrokesAsTheWebPage() throws IOException {
		var expected = webStrokes();

		var drawn = strokesOf(mazeOf(MAZE)).stream().map(WallStrokesTest::asWritten).toList();

		assertThat(drawn).containsExactlyElementsOf(expected);
	}

	private static List<String> webStrokes() throws IOException {
		try (var file = WallStrokesTest.class.getResourceAsStream("/walls-web-strokes.txt")) {
			return new String(file.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
		}
	}

	private static List<WallStroke> strokesOf(MazeSnapshot maze) {
		var outline = new MazeOutline().of(maze);
		var strokes = new ArrayList<WallStroke>();
		for (var row = 0; row < maze.nbrLines(); row++) {
			for (var column = 0; column < maze.nbrBlocksByLine(); column++) {
				strokes.addAll(WallStrokes.of(outline, column * GameMainConstants.BLOCK_SIZE,
				        row * GameMainConstants.BLOCK_SIZE));
			}
		}
		return strokes;
	}

	/**
	 * Le trait écrit comme la page web le décrit. Elle donne à un arc son centre, son rayon et ses
	 * angles dans le sens des aiguilles d'une montre : le sens de parcours n'y compte pas.
	 */
	private static String asWritten(WallStroke stroke) {
		return switch (stroke) {
			case WallStroke.Line(var x1, var y1, var x2, var y2) -> "line %d %d %d %d".formatted(x1, y1, x2, y2);
			case WallStroke.Arc(var x, var y, var diameter, var startAngle, var sweepAngle) -> {
				var radius = diameter / 2;
				var clockwiseStart = (360 - Math.max(startAngle, startAngle + sweepAngle)) % 360;
				yield "arc %d %d %d %d %d".formatted(x + radius, y + radius, radius, clockwiseStart,
				        clockwiseStart + Math.abs(sweepAngle));
			}
		};
	}

	private static MazeSnapshot mazeOf(String[] rows) {
		var cells = new ArrayList<CellSnapshot>();
		for (var row = 0; row < rows.length; row++) {
			var columns = rows[row].split(" ");
			for (var column = 0; column < columns.length; column++) {
				cells.add(cellOf(new Position(column, row), columns[column]));
			}
		}
		return new MazeSnapshot(1, cells.size() / rows.length, rows.length, cells);
	}

	private static CellSnapshot cellOf(Position position, String borders) {
		return new CellSnapshot(position, borders.contains("L"), borders.contains("U"), borders.contains("R"),
		        borders.contains("D"), borders.contains("#"), false, false, false, false,
		        GameMainConstants.NOFRUITID);
	}
}
