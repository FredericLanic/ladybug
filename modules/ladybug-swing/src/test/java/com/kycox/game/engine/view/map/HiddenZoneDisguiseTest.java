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
package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.engine.model.GameSnapshotFactory;
import com.kycox.game.engine.view.images.FruitImages;
import com.kycox.game.engine.view.map.rendering.DisplayRendering;
import com.kycox.game.engine.view.map.rendering.LinesRendering;
import com.kycox.game.engine.view.map.rendering.TilesRendering492;
import com.kycox.game.engine.view.map.rendering.TilesRendering584;
import com.kycox.game.engine.view.map.rendering.TilesRenderingRedLines;
import com.kycox.game.maze.FileLevel;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Consumer;
import com.kycox.game.presentation.MazeOutline;

/**
 * Chemins cachés : une zone cachée se dessine comme des murs pleins, et se révèle telle qu'elle est.
 * Le juge est le même labyrinthe dont le couloir est écrit en murs ({@code #}), sans zone cachée.
 */
class HiddenZoneDisguiseTest {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	private static final String HEADER = """
	        name: cachette
	        start: 1,1
	        regen: 5,5
	        """;
	private static final String BODY_BEFORE = """
	        ###########
	        #.........#
	        #.#######.#
	        """;
	private static final String BODY_AFTER = """
	        #.###########.#
	        """;
	private static final String GRID_TOP = "###########\n#.........#\n#.#######.#\n";
	private static final String GRID_BOTTOM = "#.#######.#\n#.........#\n###########\n";
	/** Le couloir caché : de (3,3) à (7,3). */
	private static final List<Position> ZONE = List.of(new Position(3, 3), new Position(4, 3), new Position(5, 3),
	        new Position(6, 3), new Position(7, 3));

	private static final MazeTheme THEME = MazeTheme.defaults();
	private final DisplayRendering displayRendering = new DisplayRendering(new MazeOutline(),
	        new LinesRendering(THEME), new TilesRendering492(), new TilesRendering584(), new TilesRenderingRedLines());
	private final MazeWallsImage wallsImage = new MazeWallsImage(displayRendering, THEME);
	private final ScreenBlockView view = new ScreenBlockView(mock(FruitImages.class), displayRendering, THEME, wallsImage,
	        mock(GameProperties.class));

	/** Le niveau d'essai : une porte en (2,3), le couloir (3,3)-(7,3) caché derrière. */
	private static MazeSnapshot hiddenMaze() {
		return mazeOf(HEADER + "door: 2,3\nhidden: 3,3-7,3\n---\n" + GRID_TOP + "#.#.....#.#\n" + GRID_BOTTOM);
	}

	/** Le même labyrinthe, le couloir écrit en murs : ce que le joueur doit croire voir. */
	private static MazeSnapshot wallsMaze() {
		var maze = mazeOf(HEADER + "---\n" + GRID_TOP + "#.#######.#\n" + GRID_BOTTOM);
		// un autre numéro de forme : la vue garde des caches par numéro, ce labyrinthe-ci n'est pas l'autre
		return new MazeSnapshot(maze.layoutVersion() + 50, maze.nbrBlocksByLine(), maze.nbrLines(), maze.cells(),
		        maze.doors());
	}

	private static MazeSnapshot mazeOf(String text) {
		var level = new FileLevel(LevelParser.parse("test", text));
		return GameSnapshotFactory.mazeOf(LevelFixtures.mazeOf(level));
	}

	private static BufferedImage paint(MazeSnapshot maze, Consumer<Graphics2D> drawing) {
		var image = new BufferedImage(maze.nbrBlocksByLine() * SIZE, maze.nbrLines() * SIZE,
		        BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		g.setColor(java.awt.Color.BLACK);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		drawing.accept(g);
		g.dispose();
		return image;
	}

	/** Les pixels des deux images sont-ils les mêmes sur ces cases ? */
	private static void assertSamePixels(BufferedImage actual, BufferedImage expected, List<Position> cells) {
		for (var cell : cells) {
			for (var y = cell.y() * SIZE; y < (cell.y() + 1) * SIZE; y++) {
				for (var x = cell.x() * SIZE; x < (cell.x() + 1) * SIZE; x++) {
					assertThat(actual.getRGB(x, y)).as("pixel (%d,%d) de la case %s", x, y, cell)
					        .isEqualTo(expected.getRGB(x, y));
				}
			}
		}
	}

	/** Comme {@link #assertSamePixels}, sans les pixels près des bords gauche et droit de la case. */
	private static void assertSamePixelsExceptEdges(BufferedImage actual, BufferedImage expected, List<Position> cells) {
		var edge = ScreenBlockView.EDGE_MARGIN + 2;
		for (var cell : cells) {
			for (var y = cell.y() * SIZE; y < (cell.y() + 1) * SIZE; y++) {
				for (var x = cell.x() * SIZE + edge; x < (cell.x() + 1) * SIZE - edge; x++) {
					assertThat(actual.getRGB(x, y)).as("pixel (%d,%d) de la case %s", x, y, cell)
					        .isEqualTo(expected.getRGB(x, y));
				}
			}
		}
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(LevelRendering.class)
	@DisplayName("Les murs réels et les murs déguisés ne sont pas la même image (même numéro de forme)")
	void realAndDisguisedWallImagesDiffer(LevelRendering rendering) {
		var hidden = hiddenMaze();
		var realWalls = wallsImage.of(hidden, rendering);
		var disguisedWalls = wallsImage.baseOf(hidden, rendering);

		var differences = 0;
		for (var y = 0; y < realWalls.getHeight(); y++) {
			for (var x = 0; x < realWalls.getWidth(); x++) {
				if (realWalls.getRGB(x, y) != disguisedWalls.getRGB(x, y)) {
					differences++;
				}
			}
		}
		assertThat(differences).as("pixels qui diffèrent").isGreaterThan(100);
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(LevelRendering.class)
	@DisplayName("Vu de l'extérieur, le couloir caché est dessiné comme un mur plein, sans ses gommes")
	void hiddenZoneLooksLikeWalls(LevelRendering rendering) {
		var hidden = hiddenMaze();
		var drawn = paint(hidden, g -> view.displayWholeMaze(g, hidden, rendering));
		var reference = wallsMaze();
		var expected = paint(reference, g -> view.displayWholeMaze(g, reference, rendering));

		assertSamePixels(drawn, expected, ZONE);
		// les murs autour du couloir : bordures recalculées comme si c'étaient des murs
		assertSamePixels(drawn, expected, List.of(new Position(3, 2), new Position(5, 2), new Position(7, 4),
		        new Position(8, 3)));
	}

	@org.junit.jupiter.api.Test
	@DisplayName("Une porte ouverte est ouverte aussi dans le labyrinthe déguisé : les contours se raccordent, sans trou")
	void openDoorIsOpenInTheDisguisedMazeToo() {
		var level = new FileLevel(LevelParser.parse("test",
		        HEADER + "door: 2,3\nhidden: 3,3-7,3\n---\n" + GRID_TOP + "#.#.....#.#\n" + GRID_BOTTOM));
		var maze = LevelFixtures.mazeOf(level);
		var door = new Position(2, 3);

		assertThat(maze.getDisguisedWalls()).contains(door);
		maze.setWall(door, false);
		assertThat(maze.getDisguisedWalls()).doesNotContain(door).contains(new Position(3, 3)); // la zone reste un mur
		maze.setWall(door, true);
		assertThat(maze.getDisguisedWalls()).contains(door);
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(LevelRendering.class)
	@DisplayName("Une porte ouverte se voit telle qu'elle est, même sans personne dans la zone : un couloir, sans fond")
	void openDoorShowsTheRealCorridorEvenWithNobodyInTheZone(LevelRendering rendering) {
		var level = new FileLevel(LevelParser.parse("test",
		        HEADER + "door: 2,3\nhidden: 3,3-7,3\n---\n" + GRID_TOP + "#.#.....#.#\n" + GRID_BOTTOM));
		var maze = LevelFixtures.mazeOf(level);
		maze.setWall(new Position(2, 3), false);
		var opened = GameSnapshotFactory.mazeOf(maze);
		var real = new MazeSnapshot(opened.layoutVersion() + 70, opened.nbrBlocksByLine(), opened.nbrLines(),
		        opened.cells(), opened.doors());
		var expected = paint(real, g -> view.displayWholeMaze(g, real, rendering));

		var drawn = paint(opened, g -> {
			view.displayWholeMaze(g, opened, rendering);
			view.displayRevealed(g, opened, rendering, java.util.Set.of(), List.of(), RADIUS);
		});

		// la case de la porte : pas d'autre trait que ceux du vrai labyrinthe (en particulier, pas de fond)
		assertSamePixels(drawn, expected, List.of(new Position(2, 3)));
		// et les cases autour de la porte : le contour déguisé se raccorde au vrai, sans trou
		assertSamePixels(drawn, expected, List.of(new Position(1, 2), new Position(1, 3), new Position(1, 4),
		        new Position(2, 2), new Position(2, 4)));
		// la zone, elle, reste un mur plein (le bout du couloir, collé à la porte, a des coins arrondis : on le laisse)
		assertSamePixels(drawn, paint(wallsMaze(), g -> view.displayWholeMaze(g, wallsMaze(), rendering)),
		        List.of(new Position(5, 3)));
	}

	/** Le centre d'une case, en pixels. */
	private static Position centreOf(int x, int y) {
		return new Position(x * SIZE + SIZE / 2, y * SIZE + SIZE / 2);
	}

	private static final double RADIUS = 1.5 * SIZE;

	private BufferedImage drawWithCircleAt(MazeSnapshot hidden, LevelRendering rendering, Position centre,
	        java.util.Set<Position> revealed) {
		return paint(hidden, g -> {
			view.displayWholeMaze(g, hidden, rendering);
			view.displayRevealed(g, hidden, rendering, revealed, List.of(centre), RADIUS);
		});
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(LevelRendering.class)
	@DisplayName("Autour d'un personnage dans la zone, un cercle montre le labyrinthe réel, avec ses gommes")
	void circleShowsTheRealMaze(LevelRendering rendering) {
		var hidden = hiddenMaze();
		var real = new MazeSnapshot(hidden.layoutVersion(), hidden.nbrBlocksByLine(), hidden.nbrLines(), hidden.cells(),
		        hidden.doors());
		var expected = paint(real, g -> view.displayWholeMaze(g, real, rendering));
		var revealed = java.util.Set.of(new Position(4, 3), new Position(5, 3), new Position(6, 3));

		var drawn = drawWithCircleAt(hidden, rendering, centreOf(5, 3), revealed);

		// la case du personnage est entièrement dans le cercle : elle est réelle
		assertSamePixels(drawn, expected, List.of(new Position(5, 3)));
		// les cases du bout, hors du cercle, restent des murs pleins
		var disguised = wallsMaze();
		var wallsOnly = paint(disguised, g -> view.displayWholeMaze(g, disguised, rendering));
		// (le cercle est dessiné quelques pixels plus grand : on ne compare pas ces pixels du bord)
		assertSamePixelsExceptEdges(drawn, wallsOnly, List.of(new Position(3, 3), new Position(7, 3)));
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(LevelRendering.class)
	@DisplayName("Le cercle suit le personnage pixel par pixel : en avançant, la case suivante se découvre")
	void circleFollowsTheCharacter(LevelRendering rendering) {
		var hidden = hiddenMaze();
		var before = drawWithCircleAt(hidden, rendering, centreOf(5, 3), java.util.Set.of(new Position(5, 3)));
		var after = drawWithCircleAt(hidden, rendering, new Position(centreOf(5, 3).x() + 40, centreOf(5, 3).y()),
		        java.util.Set.of(new Position(5, 3), new Position(6, 3)));

		assertThat(stripOf(after, new Position(7, 3))).isNotEqualTo(stripOf(before, new Position(7, 3)));
	}

	/** Les pixels de la case et de ses voisines du dessus et du dessous, du bord gauche à son tiers : le bout du couloir et ses murs. */
	private static int[] stripOf(BufferedImage image, Position cell) {
		return image.getRGB(cell.x() * SIZE, (cell.y() - 1) * SIZE, SIZE / 3, 3 * SIZE, null, 0, SIZE / 3);
	}
}
