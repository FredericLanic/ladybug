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
import com.kycox.game.engine.model.GameSnapshotFactory;
import com.kycox.game.engine.view.images.FruitImages;
import com.kycox.game.engine.view.map.rendering.DisplayRendering;
import com.kycox.game.engine.view.map.rendering.LinesRendering;
import com.kycox.game.engine.view.map.rendering.TilesRendering492;
import com.kycox.game.engine.view.map.rendering.TilesRendering584;
import com.kycox.game.engine.view.map.rendering.TilesRenderingRedLines;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.presentation.MazeOutline;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

/**
 * Murs en traits fins dessinés en tube : quatre couches (bord sombre, cœur, bande
 * claire, liseré) posées sur tout le labyrinthe, puis dorées d'un bloc pendant l'effet
 * « vie gagnée ».
 */
class TubeWallsTest {
	private static final MazeTheme FLAT = MazeTheme.defaults();
	private static final MazeTheme TUBE = FLAT.withTubeWalls(true);
	private static final LevelRendering LINES = LevelRendering.LINES_RENDERING;

	private final MazeSnapshotHolder level1 = new MazeSnapshotHolder();

	/** Le labyrinthe du niveau 1, lu une fois. */
	private static final class MazeSnapshotHolder {
		final com.kycox.game.snapshot.MazeSnapshot maze = GameSnapshotFactory
		        .mazeOf(LevelFixtures.mazeOf(LevelFixtures.level(1)));
	}

	private static MazeWallsImage wallsImage(MazeTheme theme) {
		var displayRendering = new DisplayRendering(new MazeOutline(), new LinesRendering(theme),
		        new TilesRendering492(), new TilesRendering584(), new TilesRenderingRedLines());
		return new MazeWallsImage(displayRendering, theme);
	}

	private static Set<Integer> opaqueColours(BufferedImage image) {
		var colours = new HashSet<Integer>();
		for (var y = 0; y < image.getHeight(); y++) {
			for (var x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) == 255) {
					colours.add(image.getRGB(x, y));
				}
			}
		}
		return colours;
	}

	private static long drawnPixels(BufferedImage image) {
		var count = 0L;
		for (var y = 0; y < image.getHeight(); y++) {
			for (var x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) > 0) {
					count++;
				}
			}
		}
		return count;
	}

	@Test
	@DisplayName("le tube dessine les quatre couches, le trait plat une seule couleur")
	void tubeHasAllItsLayers() {
		var tube = opaqueColours(wallsImage(TUBE).of(level1.maze, LINES));
		var flat = opaqueColours(wallsImage(FLAT).of(level1.maze, LINES));

		for (var layer : TUBE.tubeLayers()) {
			assertThat(tube).contains(layer.color().getRGB());
		}
		assertThat(flat).containsExactly(FLAT.wall().getRGB());
	}

	@Test
	@DisplayName("le tube est plus épais que le trait plat")
	void tubeIsThickerThanTheFlatStroke() {
		var tube = drawnPixels(wallsImage(TUBE).of(level1.maze, LINES));
		var flat = drawnPixels(wallsImage(FLAT).of(level1.maze, LINES));

		assertThat(tube).isGreaterThan(2 * flat);
	}

	@Test
	@DisplayName("le tube ne s'applique qu'au rendu en traits fins")
	void tubeOnlyAppliesToLines() {
		var view = new ScreenBlockView(mock(FruitImages.class), mock(DisplayRendering.class), TUBE, wallsImage(TUBE),
		        mock(GameProperties.class));

		assertThat(view.usesTubeWalls(LINES)).isTrue();
		assertThat(view.usesTubeWalls(LevelRendering.TILES_RENDERING_492)).isFalse();
		assertThat(new ScreenBlockView(mock(FruitImages.class), mock(DisplayRendering.class), FLAT, wallsImage(FLAT),
		        mock(GameProperties.class))
		        .usesTubeWalls(LINES)).isFalse();
	}

	@Test
	@DisplayName("l'effet doré teinte tout le tube en or, sans laisser de bleu")
	void goldenEffectTurnsTheWholeTubeGold() {
		var view = new ScreenBlockView(mock(FruitImages.class), mock(DisplayRendering.class), TUBE, wallsImage(TUBE),
		        mock(GameProperties.class));
		var maze = level1.maze;
		var size = com.kycox.game.tools.GameMainConstants.BLOCK_SIZE;
		var image = new BufferedImage(maze.nbrBlocksByLine() * size, maze.nbrLines() * size,
		        BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		view.displayWholeMazeGolden(g, maze, LINES);
		g.dispose();

		// les gommes et décorations gardent leurs couleurs ; aucun pixel ne garde celle d'une couche bleue du tube
		var colours = opaqueColours(image);
		for (var layer : TUBE.tubeLayers()) {
			assertThat(colours).doesNotContain(layer.color().getRGB());
		}
		assertThat(colours.stream().filter(argb -> ((argb >> 16) & 255) > 150 && (argb & 255) < 120)).isNotEmpty();
	}
}
