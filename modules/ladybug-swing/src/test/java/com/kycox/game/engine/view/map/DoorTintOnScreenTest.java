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
import com.kycox.game.presentation.MazeOutline;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/**
 * Sur l'écran, en rendu en tuiles, la teinte d'une porte ne touche que les pierres : le noir reste noir.
 * Le juge est l'image des murs déguisés, celle qu'on voit, dessinée sans porte.
 */
class DoorTintOnScreenTest {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	private static final String HEADER = """
	        name: cachette
	        start: 1,1
	        regen: 5,5
	        """;
	private static final String GRID_TOP = "###########\n#.........#\n#.#######.#\n";
	private static final String GRID_BOTTOM = "#.#######.#\n#.........#\n###########\n";

	private static final MazeTheme THEME = MazeTheme.defaults();
	private final DisplayRendering displayRendering = new DisplayRendering(new MazeOutline(),
	        new LinesRendering(THEME), new TilesRendering492(), new TilesRendering584(), new TilesRenderingRedLines());
	private final MazeWallsImage wallsImage = new MazeWallsImage(displayRendering, THEME);
	/** Une seule vue pour tous les essais d'un test : c'est elle qui garde les masques en cache. */
	private final ScreenBlockView view = new ScreenBlockView(mock(FruitImages.class), displayRendering, THEME, wallsImage,
	        mock(GameProperties.class));

	/** Porte en (2,3), couloir caché (3,3)-(7,3) derrière. */
	private static MazeSnapshot doorOnTheLeft() {
		return mazeOf(HEADER + "door: 2,3\nhidden: 3,3-7,3\n---\n" + GRID_TOP + "#.#.....#.#\n" + GRID_BOTTOM);
	}

	/** Porte en (8,3), couloir caché (3,3)-(7,3) devant elle : une autre forme de labyrinthe. */
	private static MazeSnapshot doorOnTheRight() {
		var maze = mazeOf(HEADER + "door: 8,3\nhidden: 3,3-7,3\n---\n" + GRID_TOP + "#.#.....#.#\n" + GRID_BOTTOM);
		return new MazeSnapshot(maze.layoutVersion() + 70, maze.nbrBlocksByLine(), maze.nbrLines(), maze.cells(),
		        maze.doors());
	}

	private static MazeSnapshot mazeOf(String text) {
		return GameSnapshotFactory.mazeOf(LevelFixtures.mazeOf(new FileLevel(LevelParser.parse("test", text))));
	}

	private static BufferedImage paint(MazeSnapshot maze, Consumer<Graphics2D> drawing) {
		var image = new BufferedImage(maze.nbrBlocksByLine() * SIZE, maze.nbrLines() * SIZE,
		        BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		drawing.accept(g);
		g.dispose();
		return image;
	}

	/** Ce qu'on verrait sans la teinte : l'image des murs déguisés, posée comme la vue la pose. */
	private BufferedImage withoutTint(MazeSnapshot maze, LevelRendering rendering) {
		return paint(maze, g -> g.drawImage(wallsImage.baseOf(maze, rendering), -MazeWallsImage.MARGIN,
		        -MazeWallsImage.MARGIN, null));
	}

	/** Dans la case de la porte : le noir est intact, et la teinte se voit sur de nombreux pixels. */
	private void assertBlackIntactAndStonesTinted(MazeSnapshot maze, LevelRendering rendering) {
		var door = maze.doors().get(0).cell();
		var drawn = paint(maze, g -> view.displayWholeMaze(g, maze, rendering));
		var plain = withoutTint(maze, rendering);

		var tinted = 0;
		for (var y = door.y() * SIZE; y < (door.y() + 1) * SIZE; y++) {
			for (var x = door.x() * SIZE; x < (door.x() + 1) * SIZE; x++) {
				var before = plain.getRGB(x, y);
				var after = drawn.getRGB(x, y);
				if ((before & 0xFFFFFF) == 0) {
					assertThat(after).as("le noir (%d,%d) reste noir en %s", x, y, rendering).isEqualTo(before);
				} else if (after != before) {
					tinted++;
				}
			}
		}
		assertThat(tinted).as("pixels de pierre teintés en %s", rendering).isGreaterThan(SIZE * SIZE / 4);
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(value = LevelRendering.class, names = "LINES_RENDERING", mode = EnumSource.Mode.EXCLUDE)
	@DisplayName("En tuiles, le noir de la case de la porte reste noir et les pierres sont teintées")
	void blackStaysBlackAndStonesAreTinted(LevelRendering rendering) {
		assertBlackIntactAndStonesTinted(doorOnTheLeft(), rendering);
	}

	@Test
	@DisplayName("Changer de rendu avec la même vue ne réutilise pas le masque du rendu précédent")
	void changingTheRenderingDoesNotReuseTheOldMask() {
		var maze = doorOnTheLeft();
		for (var rendering : new LevelRendering[] { LevelRendering.TILES_RENDERING_492,
		        LevelRendering.TILES_RENDERING_584, LevelRendering.TILES_RENDERING_REDLINES,
		        LevelRendering.TILES_RENDERING_492 }) {
			assertBlackIntactAndStonesTinted(maze, rendering);
		}
	}

	@Test
	@DisplayName("Une nouvelle forme de labyrinthe, avec la même vue, ne garde pas l'ancien masque")
	void aNewLayoutGetsItsOwnMask() {
		var rendering = LevelRendering.TILES_RENDERING_492;

		assertBlackIntactAndStonesTinted(doorOnTheLeft(), rendering);
		assertBlackIntactAndStonesTinted(doorOnTheRight(), rendering);
		assertBlackIntactAndStonesTinted(doorOnTheLeft(), rendering);
	}

	@Test
	@DisplayName("Dessiner deux fois de suite donne la même image (le masque en cache ne dérive pas)")
	void drawingTwiceGivesTheSameImage() {
		var maze = doorOnTheLeft();
		var rendering = LevelRendering.TILES_RENDERING_492;

		var first = paint(maze, g -> view.displayWholeMaze(g, maze, rendering));
		var second = paint(maze, g -> view.displayWholeMaze(g, maze, rendering));

		for (var y = 0; y < first.getHeight(); y++) {
			for (var x = 0; x < first.getWidth(); x++) {
				assertThat(second.getRGB(x, y)).isEqualTo(first.getRGB(x, y));
			}
		}
	}

	@Test
	@DisplayName("Le masque suit le labyrinthe déguisé : les bords de la case coïncident avec les murs vus")
	void maskFollowsTheDisguisedMaze() {
		var maze = doorOnTheLeft();
		var rendering = LevelRendering.TILES_RENDERING_492;
		var drawn = paint(maze, g -> view.displayWholeMaze(g, maze, rendering));
		var plain = withoutTint(maze, rendering);
		var door = maze.doors().get(0).cell();

		// la colonne de bord gauche de la case, où les pierres s'effacent dans le noir : aucun pixel n'est teinté
		var changedInEdge = 0;
		for (var y = door.y() * SIZE; y < (door.y() + 1) * SIZE; y++) {
			for (var x = door.x() * SIZE; x < door.x() * SIZE + 6; x++) {
				if (drawn.getRGB(x, y) != plain.getRGB(x, y) && (plain.getRGB(x, y) & 0xFFFFFF) == 0) {
					changedInEdge++;
				}
			}
		}
		assertThat(changedInEdge).isZero();
	}

	@Test
	@DisplayName("Le labyrinthe sans porte n'a aucune teinte : l'image est celle des murs")
	void noDoorNoTint() {
		var withDoor = doorOnTheLeft();
		var noDoor = new MazeSnapshot(withDoor.layoutVersion() + 90, withDoor.nbrBlocksByLine(), withDoor.nbrLines(),
		        withDoor.cells(), java.util.List.of());
		var rendering = LevelRendering.TILES_RENDERING_492;

		var drawn = paint(noDoor, g -> view.displayWholeMaze(g, noDoor, rendering));
		var plain = withoutTint(noDoor, rendering);

		var door = new Position(2, 3);
		for (var y = door.y() * SIZE; y < (door.y() + 1) * SIZE; y++) {
			for (var x = door.x() * SIZE; x < (door.x() + 1) * SIZE; x++) {
				assertThat(drawn.getRGB(x, y)).isEqualTo(plain.getRGB(x, y));
			}
		}
	}
}
