package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;

/** Une porte se dessine sur une image : fermée, à moitié, ouverte (étape 7 bis.1). */
class DoorPainterTest {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	private static final Position DOOR = new Position(1, 1);
	private final MazeTheme theme = MazeTheme.defaults();

	/** Grille 3×3 : la porte au centre, couloir de gauche à droite (murs au-dessus et en dessous). */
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

	private BufferedImage draw(MazeSnapshot maze) {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		DoorPainter.draw(g2d, maze, maze.doors().get(0), 0, 0, theme);
		g2d.dispose();
		return image;
	}

	/** Vrai si le pixel est plein (barre ou cadre) ; la teinte légère du mur ne compte pas. */
	private static boolean isDrawn(BufferedImage image, int px, int py) {
		return new Color(image.getRGB(px, py), true).getAlpha() == 255;
	}

	@Test
	void closedDoorBarsTheWholePassage() {
		var image = draw(maze(true, 0.0)); // couloir horizontal : barre verticale

		assertThat(isDrawn(image, SIZE / 2, 2)).isTrue(); // en haut de la case
		assertThat(isDrawn(image, SIZE / 2, SIZE / 2)).isTrue();
		assertThat(isDrawn(image, SIZE / 2, SIZE - 6)).isTrue(); // en bas de la case
	}

	@Test
	void halfOpenDoorOnlyBarsHalfOfTheCell() {
		var image = draw(maze(true, 0.5));

		assertThat(isDrawn(image, SIZE / 2, SIZE / 4)).isTrue();
		assertThat(isDrawn(image, SIZE / 2, SIZE / 2 + 6)).isFalse();
	}

	@Test
	void openDoorOnlyKeepsItsFrame() {
		var image = draw(maze(true, 1.0));

		assertThat(isDrawn(image, SIZE / 2, SIZE / 2)).isFalse(); // le milieu est libre
		assertThat(isDrawn(image, SIZE / 2, 1)).isTrue(); // montant du haut
		assertThat(isDrawn(image, SIZE / 2, SIZE - 2)).isTrue(); // montant du bas
		assertThat(isDrawn(image, 2, SIZE / 2)).isFalse();
	}

	@Test
	void verticalPassageGetsAHorizontalBar() {
		var image = draw(maze(false, 0.0));

		assertThat(isDrawn(image, 2, SIZE / 2)).isTrue(); // barre sur toute la largeur
		assertThat(isDrawn(image, SIZE - 6, SIZE / 2)).isTrue();
		assertThat(isDrawn(image, SIZE / 2, 2)).isFalse(); // rien en haut au milieu (que la teinte légère)
	}

	@Test
	void doorColourDiffersFromTheWallColour() {
		assertThat(theme.door()).isNotEqualTo(theme.wall());
		assertThat(theme.doorFrame()).isNotEqualTo(theme.door());
	}
}
