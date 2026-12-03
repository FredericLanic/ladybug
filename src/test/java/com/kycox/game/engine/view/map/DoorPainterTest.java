package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;

/** Une porte se dessine sur une image : discrètement, et elle s'estompe en s'ouvrant (étape 7 bis.1). */
class DoorPainterTest {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	private static final Position DOOR = new Position(1, 1);
	private final MazeTheme theme = MazeTheme.defaults();

	/** Grille 3×3 : la porte au centre ; couloir de gauche à droite, ou de haut en bas. */
	private static MazeSnapshot maze(boolean horizontalPassage, double openness) {
		var cells = new ArrayList<CellSnapshot>();
		for (var y = 0; y < 3; y++) {
			for (var x = 0; x < 3; x++) {
				var onAxis = horizontalPassage ? y == 1 : x == 1;
				var wall = !onAxis || x == 1 && y == 1 && openness < 0.5;
				cells.add(new CellSnapshot(new Position(x, y), false, false, false, false, wall, false, false, false,
				        false, GameMainConstants.NOFRUITID));
			}
		}
		return new MazeSnapshot(1, 3, 3, cells, List.of(new DoorSnapshot(DOOR, openness)));
	}

	private BufferedImage draw(MazeSnapshot maze, LevelRendering rendering) {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		DoorPainter.draw(g2d, maze, maze.doors().get(0), 0, 0, theme, rendering);
		g2d.dispose();
		return image;
	}

	private static int alphaAt(BufferedImage image, int px, int py) {
		return new Color(image.getRGB(px, py), true).getAlpha();
	}

	// --- rendu en tuiles : une teinte très légère ---

	@Test
	void closedDoorInTilesIsOnlyVeryLightlyTinted() {
		var image = draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_492);

		for (var point : new int[][] { { SIZE / 2, SIZE / 2 }, { 3, 3 }, { SIZE - 4, SIZE - 4 }, { SIZE / 2, 3 } }) {
			assertThat(alphaAt(image, point[0], point[1])).as("teinte").isBetween(1, 80); // jamais opaque : pas de barre
		}
	}

	@Test
	void tintFadesAsTheDoorOpensAndIsGoneWhenOpen() {
		var closed = alphaAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);
		var half = alphaAt(draw(maze(true, 0.5), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);
		var open = alphaAt(draw(maze(true, 1.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);

		assertThat(closed).isGreaterThan(half);
		assertThat(half).isGreaterThan(0);
		assertThat(open).isZero();
	}

	@Test
	void everyTilesRenderingGetsTheSameTint() {
		var reference = alphaAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);

		assertThat(alphaAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_584), SIZE / 2, SIZE / 2))
		        .isEqualTo(reference);
		assertThat(alphaAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_REDLINES), SIZE / 2, SIZE / 2))
		        .isEqualTo(reference);
	}

	// --- rendu en traits : une ligne discrète sur les côtés du passage ---

	@Test
	void closedDoorInLinesDrawsADiscreetLineOnEachSideWhereLadybugPasses() {
		var image = draw(maze(true, 0.0), LevelRendering.LINES_RENDERING); // passage de gauche à droite

		assertThat(alphaAt(image, 2, SIZE / 2 + 10)).as("côté gauche").isBetween(170, 210); // visible, sans dominer les murs
		assertThat(alphaAt(image, SIZE - 2, SIZE / 2 + 10)).as("côté droit").isBetween(170, 210);
		assertThat(alphaAt(image, SIZE / 2 + 10, 2)).as("pas de ligne en haut").isZero();
	}

	@Test
	void closedDoorInLinesHasNoBarInTheMiddle() {
		var image = draw(maze(true, 0.0), LevelRendering.LINES_RENDERING);

		for (var py = 6; py < SIZE - 6; py += 3) {
			for (var px = 8; px < SIZE - 8; px += 3) {
				assertThat(alphaAt(image, px, py)).as("(" + px + "," + py + ")").isZero();
			}
		}
	}

	@Test
	void linesFadeAsTheDoorOpensAndAreGoneWhenOpen() {
		var closed = alphaAt(draw(maze(true, 0.0), LevelRendering.LINES_RENDERING), 2, SIZE / 2 + 10);
		var half = alphaAt(draw(maze(true, 0.5), LevelRendering.LINES_RENDERING), 2, SIZE / 2 + 10);
		var open = alphaAt(draw(maze(true, 1.0), LevelRendering.LINES_RENDERING), 2, SIZE / 2 + 10);

		assertThat(closed).isGreaterThan(half);
		assertThat(half).isGreaterThan(0);
		assertThat(open).isZero();
	}

	@Test
	void verticalPassageGetsHorizontalLines() {
		var image = draw(maze(false, 0.0), LevelRendering.LINES_RENDERING); // passage de haut en bas

		assertThat(alphaAt(image, SIZE / 2 + 10, 2)).as("ligne en haut").isBetween(170, 210);
		assertThat(alphaAt(image, SIZE / 2 + 10, SIZE - 2)).as("ligne en bas").isBetween(170, 210);
		assertThat(alphaAt(image, 2, SIZE / 2 + 10)).as("pas de ligne à gauche").isZero();
	}

	@Test
	void lineColourIsVioletInTheRangeOfTheWalls() {
		var line = theme.doorLine();

		assertThat(line.getBlue()).as("reste bleu-violet").isGreaterThan(200);
		assertThat(line.getRed()).as("tiré vers le violet").isGreaterThan(theme.wall().getRed());
		assertThat(line.getGreen()).as("pas de vert").isLessThan(80);
	}

	// --- clignotement : une porte dont un personnage à pouvoir s'approche pulse ---

	private BufferedImage drawApproached(LevelRendering rendering, long nowMs) {
		var calm = maze(true, 0.0);
		var maze = new MazeSnapshot(1, 3, 3, calm.cells(), List.of(new DoorSnapshot(DOOR, 0.0, true)));
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		DoorPainter.draw(g2d, maze, maze.doors().get(0), 0, 0, theme, rendering, nowMs);
		g2d.dispose();
		return image;
	}

	@Test
	void pulseGoesFromRestToFullTwiceASecond() {
		assertThat(DoorPainter.pulse(0)).isZero();
		assertThat(DoorPainter.pulse(250)).isEqualTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
		assertThat(DoorPainter.pulse(500)).isZero();
	}

	@Test
	void approachedDoorInTilesPulsesBetweenRestAndStrongerTint() {
		var rest = alphaAt(drawApproached(LevelRendering.TILES_RENDERING_492, 0), SIZE / 2, SIZE / 2);
		var strong = alphaAt(drawApproached(LevelRendering.TILES_RENDERING_492, 250), SIZE / 2, SIZE / 2);
		var calm = alphaAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);

		assertThat(rest).isEqualTo(calm); // au creux de la pulsation : la teinte de repos
		assertThat(strong).isGreaterThan(rest);
	}

	@Test
	void approachedDoorInLinesPulsesToo() {
		var rest = alphaAt(drawApproached(LevelRendering.LINES_RENDERING, 0), 2, SIZE / 2);
		var strong = alphaAt(drawApproached(LevelRendering.LINES_RENDERING, 250), 2, SIZE / 2);

		assertThat(strong).isGreaterThan(rest);
	}
}
