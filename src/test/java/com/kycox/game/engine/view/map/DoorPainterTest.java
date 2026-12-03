package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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

	/** Le gris clair de la « tuile » sur laquelle la teinte se pose, dans les tests en tuiles. */
	private static final int TILE_GREY = 200;

	/** Une image vide ; en tuiles, une tuile claire opaque (la teinte ne se pose que sur du dessin, pas sur du noir). */
	private static BufferedImage canvas(LevelRendering rendering) {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		if (rendering != LevelRendering.LINES_RENDERING) {
			var g = image.createGraphics();
			g.setColor(new Color(TILE_GREY, TILE_GREY, TILE_GREY));
			g.fillRect(0, 0, SIZE, SIZE);
			g.dispose();
		}
		return image;
	}

	/** De combien la teinte a déplacé la couleur du pixel par rapport à la tuile grise (0 : intacte). */
	private static int shiftAt(BufferedImage image, int px, int py) {
		var c = new Color(image.getRGB(px, py), true);
		return Math.abs(c.getRed() - TILE_GREY) + Math.abs(c.getGreen() - TILE_GREY)
		        + Math.abs(c.getBlue() - TILE_GREY);
	}

	private BufferedImage draw(MazeSnapshot maze, LevelRendering rendering) {
		var image = canvas(rendering);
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
			assertThat(shiftAt(image, point[0], point[1])).as("teinte").isBetween(1, 80); // jamais opaque : pas de barre
		}
	}

	@Test
	void tintDoesNotLightUpTheBlackOfTheTile() {
		var image = canvas(LevelRendering.TILES_RENDERING_492);
		var g = image.createGraphics();
		g.setColor(Color.BLACK);
		g.fillRect(SIZE / 4, SIZE / 4, SIZE / 2, SIZE / 2); // le noir au milieu de la tuile
		g.dispose();
		var mask = DoorPainter.tintMask(image, theme.door()); // le masque se tire de la tuile elle-même
		var g2d = image.createGraphics();
		var maze = maze(true, 0.0);
		DoorPainter.draw(g2d, maze, maze.doors().get(0), 0, 0, theme, LevelRendering.TILES_RENDERING_492, 250L,
		        Set.of(), mask);
		g2d.dispose();

		assertThat(image.getRGB(SIZE / 2, SIZE / 2)).as("le noir reste noir").isEqualTo(Color.BLACK.getRGB());
		assertThat(shiftAt(image, 2, 2)).as("le dessin est teinté").isPositive();
	}

	@Test
	void tintFadesAsTheDoorOpensAndIsGoneWhenOpen() {
		var closed = shiftAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);
		var half = shiftAt(draw(maze(true, 0.5), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);
		var open = shiftAt(draw(maze(true, 1.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);

		assertThat(closed).isGreaterThan(half);
		assertThat(half).isGreaterThan(0);
		assertThat(open).isZero();
	}

	@Test
	void everyTilesRenderingGetsTheSameTint() {
		var reference = shiftAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);

		assertThat(shiftAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_584), SIZE / 2, SIZE / 2))
		        .isEqualTo(reference);
		assertThat(shiftAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_REDLINES), SIZE / 2, SIZE / 2))
		        .isEqualTo(reference);
	}

	// --- rendu en traits : le trait du mur de chaque côté de la porte devient un pointillé violet ---

	/**
	 * La plus forte intensité de bleu sur la face de la porte : à gauche ({@code first}) ou à droite pour un
	 * passage horizontal, en haut ou en bas pour un passage vertical, pondérée par l'opacité du pointillé.
	 */
	private static int faceBlue(BufferedImage image, boolean horizontalPassage, boolean first) {
		var max = 0;
		for (var along = 0; along < SIZE; along++) {
			for (var across : first ? new int[] { 0, 1 } : new int[] { SIZE - 2, SIZE - 1 }) {
				var colour = new Color(horizontalPassage ? image.getRGB(across, along) : image.getRGB(along, across), true);
				max = Math.max(max, colour.getBlue() * colour.getAlpha() / 255); // intensité réelle : bleu pondéré par l'opacité
			}
		}
		return max;
	}

	/** Y a-t-il des blancs dans le pointillé de la face (des pixels noirs entre deux tirets) ? */
	private static boolean faceHasGaps(BufferedImage image, boolean first) {
		var x = first ? 0 : SIZE - 1;
		var sawDash = false;
		for (var y = 6; y < SIZE - 6; y++) {
			var blue = new Color(image.getRGB(x, y), true).getBlue();
			if (blue > 0) {
				sawDash = true;
			} else if (sawDash) {
				return true;
			}
		}
		return false;
	}

	@Test
	void closedDoorInLinesDashesTheWallFaceOnEachSideWhereLadybugPasses() {
		var image = draw(maze(true, 0.0), LevelRendering.LINES_RENDERING); // passage de gauche à droite

		assertThat(faceBlue(image, true, true)).as("côté gauche").isGreaterThan(100);
		assertThat(faceBlue(image, true, false)).as("côté droit").isGreaterThan(100);
		assertThat(faceHasGaps(image, true)).as("pointillé, pas trait plein").isTrue();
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
	void dashedFacesFadeAsTheDoorOpensAndAreGoneOnceItIsPassable() {
		var closed = faceBlue(draw(maze(true, 0.0), LevelRendering.LINES_RENDERING), true, true);
		var ajar = faceBlue(draw(maze(true, 0.25), LevelRendering.LINES_RENDERING), true, true);
		var passable = faceBlue(draw(maze(true, 0.5), LevelRendering.LINES_RENDERING), true, true);
		var open = faceBlue(draw(maze(true, 1.0), LevelRendering.LINES_RENDERING), true, true);

		assertThat(closed).isGreaterThan(ajar);
		assertThat(ajar).isGreaterThan(0);
		assertThat(passable).as("la porte laisse passer : plus rien en travers du chemin").isZero();
		assertThat(open).isZero();
	}

	@Test
	void verticalPassageDashesTheTopAndBottomFaces() {
		var image = draw(maze(false, 0.0), LevelRendering.LINES_RENDERING); // passage de haut en bas

		assertThat(faceBlue(image, false, true)).as("face du haut").isGreaterThan(100);
		assertThat(faceBlue(image, false, false)).as("face du bas").isGreaterThan(100);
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
		var image = canvas(rendering);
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
		var rest = shiftAt(drawApproached(LevelRendering.TILES_RENDERING_492, 0), SIZE / 2, SIZE / 2);
		var strong = shiftAt(drawApproached(LevelRendering.TILES_RENDERING_492, 250), SIZE / 2, SIZE / 2);
		var calm = shiftAt(draw(maze(true, 0.0), LevelRendering.TILES_RENDERING_492), SIZE / 2, SIZE / 2);

		assertThat(rest).isEqualTo(calm); // au creux de la pulsation : la teinte de repos
		assertThat(strong).isGreaterThan(rest);
	}

	@Test
	void approachedDoorInLinesPulsesToo() {
		var rest = faceBlue(drawApproached(LevelRendering.LINES_RENDERING, 0), true, true);
		var strong = faceBlue(drawApproached(LevelRendering.LINES_RENDERING, 250), true, true);

		assertThat(strong).isGreaterThan(rest);
	}

	private BufferedImage drawWithHiddenRightSide(Set<Position> revealed) {
		var plain = maze(true, 0.0);
		var maze = new MazeSnapshot(1, 3, 3, plain.cells(), plain.doors(), Set.of(new Position(2, 1)));
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		DoorPainter.draw(g2d, maze, maze.doors().get(0), 0, 0, theme, LevelRendering.LINES_RENDERING, 0, revealed);
		g2d.dispose();
		return image;
	}

	@Test
	void linesModeDrawsNoLineOnTheSideOfAnUnrevealedHiddenCell() {
		var image = drawWithHiddenRightSide(Set.of());

		assertThat(faceBlue(image, true, true)).as("côté visible").isPositive();
		assertThat(faceBlue(image, true, false)).as("côté caché").isZero();
	}

	@Test
	void linesModeDrawsTheHiddenSideLineOnceTheCellIsRevealed() {
		var image = drawWithHiddenRightSide(Set.of(new Position(2, 1)));

		assertThat(faceBlue(image, true, false)).isPositive();
	}

	@Test
	void tubeWallsAreErasedWideEnoughUnderTheDashedFace() {
		var tube = theme.withTubeWalls(true);
		var maze = maze(true, 0.0);
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		DoorPainter.draw(g2d, maze, maze.doors().get(0), 0, 0, tube, LevelRendering.LINES_RENDERING);
		g2d.dispose();
		var plain = draw(maze(true, 0.0), LevelRendering.LINES_RENDERING);

		// le tube a un bord sombre de 4 épaisseurs : l'effaceur de la face de droite doit le couvrir (jusqu'à 4 pixels)
		assertThat(alphaAt(image, SIZE - 5, SIZE / 2)).as("effacé").isEqualTo(255);
		assertThat(alphaAt(plain, SIZE - 5, SIZE / 2)).as("trait plat : rien de plus que son trait").isZero();
		// la face de gauche, côté couloir ouvert, garde le bleu du mur : rien n'est effacé
		assertThat(alphaAt(image, 4, SIZE / 2)).as("le mur continue").isZero();
	}

}
