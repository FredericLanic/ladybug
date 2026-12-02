package com.kycox.game.engine.view.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.model.GameSnapshotFactory;
import com.kycox.game.engine.view.map.rendering.DisplayRendering;
import com.kycox.game.engine.view.map.rendering.LinesRendering;
import com.kycox.game.engine.view.map.rendering.TilesRendering492;
import com.kycox.game.engine.view.map.rendering.TilesRendering584;
import com.kycox.game.engine.view.map.rendering.TilesRenderingRedLines;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.testutil.LevelFixtures;

/**
 * 7E-2 : dessiner le labyrinthe avec l'image pré-rendue des murs doit donner
 * exactement les mêmes pixels que l'ancien dessin case par case.
 */
class MazeWallsImageTest {

	private static final MazeTheme THEME = MazeTheme.defaults();
	private final DisplayRendering displayRendering = new DisplayRendering(new MazeOutline(),
	        new LinesRendering(THEME), new TilesRendering492(), new TilesRendering584(), new TilesRenderingRedLines());
	private final MazeWallsImage wallsImage = new MazeWallsImage(displayRendering, THEME);
	private final ScreenBlockView view = new ScreenBlockView(mock(Fruits.class), displayRendering, THEME, wallsImage);

	static Stream<Object[]> levelsAndRenderings() {
		return IntStream.rangeClosed(1, 8).boxed().flatMap(level -> Stream.of(LevelRendering.values())
		        .map(rendering -> new Object[] { level, rendering }));
	}

	@ParameterizedTest(name = "niveau {0}, {1}")
	@MethodSource("levelsAndRenderings")
	@DisplayName("l'image pré-rendue donne les mêmes pixels que le dessin case par case")
	void sameAsCellByCell(int level, LevelRendering rendering) {
		var maze = GameSnapshotFactory.mazeOf(LevelFixtures.mazeOf(LevelFixtures.level(level)));

		var expected = paint(maze, g -> {
			var size = GameMainConstants.BLOCK_SIZE;
			for (var y = 0; y < maze.nbrLines() * size; y += size) {
				for (var x = 0; x < maze.nbrBlocksByLine() * size; x += size) {
					view.display(g, maze, rendering, x, y, false);
				}
			}
		});
		var actual = paint(maze, g -> view.displayWholeMaze(g, maze, rendering));

		for (var y = 0; y < expected.getHeight(); y++) {
			for (var x = 0; x < expected.getWidth(); x++) {
				assertEquals(expected.getRGB(x, y), actual.getRGB(x, y), "pixel " + x + "," + y);
			}
		}
	}

	@Test
	@DisplayName("l'image est gardée tant que le niveau et le style ne changent pas")
	void imageIsKept() {
		var maze = GameSnapshotFactory.mazeOf(LevelFixtures.mazeOf(LevelFixtures.level(1)));
		var first = wallsImage.of(maze, LevelRendering.LINES_RENDERING);
		assertSame(first, wallsImage.of(maze, LevelRendering.LINES_RENDERING));
		assertNotSame(first, wallsImage.of(maze, LevelRendering.TILES_RENDERING_492));
	}

	/** Un fond noir (comme l'écran de jeu), avec la même marge de chaque côté. */
	private static BufferedImage paint(MazeSnapshot maze, java.util.function.Consumer<java.awt.Graphics2D> drawing) {
		var size = GameMainConstants.BLOCK_SIZE;
		var margin = MazeWallsImage.MARGIN;
		var image = new BufferedImage(maze.nbrBlocksByLine() * size + 2 * margin, maze.nbrLines() * size + 2 * margin,
		        BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		g.translate(margin, margin);
		drawing.accept(g);
		g.dispose();
		return image;
	}

	private static void assertNotSame(Object a, Object b) {
		org.junit.jupiter.api.Assertions.assertNotSame(a, b);
	}
}
