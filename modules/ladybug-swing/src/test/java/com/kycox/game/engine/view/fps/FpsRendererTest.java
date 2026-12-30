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
package com.kycox.game.engine.view.fps;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.testutil.Mazes;
import com.kycox.game.tools.Position;
import com.kycox.game.presentation.RayCaster;

/**
 * Le dessin à la première personne : on peint une image en mémoire dans une pièce de 5 × 5
 * cases, caméra tournée vers l'est, et on regarde les pixels de la colonne centrale.
 */
class FpsRendererTest {
	private static final int WIDTH = 120;
	private static final int HEIGHT = 100;
	private static final int CENTER = WIDTH / 2;

	/** Peint la pièce depuis la case (cameraX, 2,5), le regard vers l'est. */
	private static BufferedImage paintFrom(double cameraX) {
		var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		var g2d = image.createGraphics();
		FpsRenderer.render(g2d, Mazes.emptyRoom(5), cameraX, 2.5, 0, WIDTH, HEIGHT);
		g2d.dispose();
		return image;
	}

	/** Nombre de pixels de la colonne qui ne sont ni du plafond ni du sol, donc du mur. */
	private static int wallPixelsInColumn(BufferedImage image, int column) {
		var count = 0;
		for (var y = 0; y < HEIGHT; y++) {
			var rgb = image.getRGB(column, y);
			if (rgb != FpsRenderer.CEILING.getRGB() && rgb != FpsRenderer.FLOOR.getRGB()) {
				count++;
			}
		}
		return count;
	}

	@Test
	@DisplayName("Le haut de l'écran est le plafond et le bas est le sol")
	void ceilingAboveAndFloorBelow() {
		var image = paintFrom(0.5);

		assertThat(image.getRGB(CENTER, 0)).isEqualTo(FpsRenderer.CEILING.getRGB());
		assertThat(image.getRGB(CENTER, HEIGHT - 1)).isEqualTo(FpsRenderer.FLOOR.getRGB());
	}

	@Test
	@DisplayName("Le mur est dessiné au milieu de l'écran, centré en hauteur")
	void wallIsDrawnInTheMiddle() {
		var image = paintFrom(0.5);

		assertThat(image.getRGB(CENTER, HEIGHT / 2)).isNotIn(FpsRenderer.CEILING.getRGB(), FpsRenderer.FLOOR.getRGB());
	}

	@Test
	@DisplayName("Un mur proche est plus haut qu'un mur lointain")
	void nearWallIsTallerThanFarWall() {
		var far = wallPixelsInColumn(paintFrom(0.5), CENTER);
		var near = wallPixelsInColumn(paintFrom(3.5), CENTER);

		assertThat(near).isGreaterThan(far);
	}

	@Test
	@DisplayName("Un mur lointain est plus sombre qu'un mur proche")
	void farWallIsDarker() {
		var far = new Color(paintFrom(0.5).getRGB(CENTER, HEIGHT / 2));
		var near = new Color(paintFrom(3.5).getRGB(CENTER, HEIGHT / 2));

		assertThat(far.getBlue()).isLessThan(near.getBlue());
	}

	@Test
	@DisplayName("Les faces nord et sud sont plus sombres que les faces est et ouest")
	void sideFacesAreDarker() {
		var front = FpsRenderer.wallColor(RayCaster.Face.WEST, 2);
		var side = FpsRenderer.wallColor(RayCaster.Face.NORTH, 2);

		assertThat(side.getBlue()).isLessThan(front.getBlue());
	}

	@Test
	@DisplayName("Un mur au-delà de la profondeur maximale garde une luminosité minimale")
	void veryFarWallIsNotBlack() {
		var color = FpsRenderer.wallColor(RayCaster.Face.WEST, 100);

		assertThat(color.getBlue()).isPositive();
	}

	/** Peint une pièce de 5 × 5 cases depuis (0,5 ; 2,5), regard vers l'est, avec ces objets. */
	private static BufferedImage paintWithSprites(MazeSnapshot maze, List<FpsRenderer.Sprite> sprites) {
		var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		var g2d = image.createGraphics();
		FpsRenderer.render(g2d, maze, 0.5, 2.5, 0, WIDTH, HEIGHT, sprites);
		g2d.dispose();
		return image;
	}

	/** Un disque de la taille d'une gomme ordinaire, au niveau des yeux. */
	private static FpsRenderer.Sprite disc(double x, Color color) {
		return new FpsRenderer.Sprite(x, 2.5, 0.3, 0, color);
	}

	/**
	 * Nombre de pixels de la colonne centrale qui appartiennent à un objet rouge : le rouge y dépasse
	 * 90, ce qu'aucun mur (70 au plus) ni le sol (45) n'atteint, même au plus sombre d'un objet (102).
	 */
	private static int redPixelsInCenterColumn(BufferedImage image) {
		var count = 0;
		for (var y = 0; y < HEIGHT; y++) {
			if (new Color(image.getRGB(CENTER, y)).getRed() > 90) {
				count++;
			}
		}
		return count;
	}

	@Test
	@DisplayName("Un objet devant la caméra est dessiné à l'écran, dans sa couleur éclairée selon la distance")
	void spriteInFrontIsDrawn() {
		var image = paintWithSprites(Mazes.emptyRoom(5), List.of(disc(3.5, Color.RED)));

		assertThat(image.getRGB(CENTER, HEIGHT / 2)).isEqualTo(FpsRenderer.spriteColor(Color.RED, 3).getRGB());
	}

	@Test
	@DisplayName("Un objet derrière la caméra n'est pas dessiné")
	void spriteBehindTheCameraIsNotDrawn() {
		var image = paintWithSprites(Mazes.emptyRoom(5), List.of(disc(-0.5, Color.RED)));

		assertThat(redPixelsInCenterColumn(image)).isZero();
	}

	@Test
	@DisplayName("Un objet derrière un mur est caché par lui")
	void spriteBehindAWallIsHidden() {
		var wallAt2 = Mazes.room(5, cell -> cell.coordinate().equals(new Position(1, 2))
		        ? new CellSnapshot(cell.coordinate(), false, false, true, false, false, false, false, false, false, 0)
		        : cell);

		var image = paintWithSprites(wallAt2, List.of(disc(3.5, Color.RED)));

		assertThat(redPixelsInCenterColumn(image)).isZero();
	}

	@Test
	@DisplayName("Un objet proche est plus grand qu'un objet lointain")
	void nearSpriteIsBiggerThanFarSprite() {
		var near = redPixelsInCenterColumn(paintWithSprites(Mazes.emptyRoom(5), List.of(disc(1.5, Color.RED))));
		var far = redPixelsInCenterColumn(paintWithSprites(Mazes.emptyRoom(5), List.of(disc(3.5, Color.RED))));

		assertThat(near).isGreaterThan(far);
	}

	@Test
	@DisplayName("Un objet proche recouvre un objet lointain, quel que soit l'ordre de la liste")
	void nearSpriteCoversFarSprite() {
		var near = disc(1.5, Color.RED);
		var far = disc(3.5, Color.GREEN);

		var expected = FpsRenderer.spriteColor(Color.RED, 1).getRGB();
		assertThat(paintWithSprites(Mazes.emptyRoom(5), List.of(near, far)).getRGB(CENTER, HEIGHT / 2)).isEqualTo(expected);
		assertThat(paintWithSprites(Mazes.emptyRoom(5), List.of(far, near)).getRGB(CENTER, HEIGHT / 2)).isEqualTo(expected);
	}

	@Test
	@DisplayName("Un objet hors du champ de vision ne change pas l'image")
	void spriteOutsideTheViewChangesNothing() {
		var side = new FpsRenderer.Sprite(1.5, 4.9, 0.3, 0, Color.RED);

		var with = paintWithSprites(Mazes.emptyRoom(5), List.of(side));
		var without = paintWithSprites(Mazes.emptyRoom(5), List.of());

		for (var y = 0; y < HEIGHT; y++) {
			for (var x = 0; x < WIDTH; x++) {
				assertThat(with.getRGB(x, y)).isEqualTo(without.getRGB(x, y));
			}
		}
	}

	/** Une pièce de 5 × 5 cases avec un mur à l'est de la case donnée. */
	private static MazeSnapshot roomWithWallEastOf(int x, int y) {
		return Mazes.room(5, cell -> cell.coordinate().equals(new Position(x, y))
		        ? new CellSnapshot(cell.coordinate(), false, false, true, false, false, false, false, false, false, 0)
		        : cell);
	}

	/** Un fantôme rouge au niveau des yeux. */
	private static FpsRenderer.Sprite ghostAt(double x, double y, FpsRenderer.Kind kind) {
		return new FpsRenderer.Sprite(x, y, 0.28, 0, Color.RED, kind);
	}

	/** Nombre de pixels d'une colonne dont le rouge dépasse 90 (voir {@link #redPixelsInCenterColumn}). */
	private static int redPixelsInColumn(BufferedImage image, int column) {
		var count = 0;
		for (var y = 0; y < HEIGHT; y++) {
			if (new Color(image.getRGB(column, y)).getRed() > 90) {
				count++;
			}
		}
		return count;
	}

	@Test
	@DisplayName("Un fantôme est dessiné de sa couleur, avec des yeux blancs")
	void ghostHasABodyAndWhiteEyes() {
		var image = paintWithSprites(Mazes.emptyRoom(5), List.of(ghostAt(3.5, 2.5, FpsRenderer.Kind.GHOST)));

		// entre les deux yeux, le corps ; autour, les yeux (blancs, assombris par la distance)
		assertThat(image.getRGB(CENTER, HEIGHT / 2)).isEqualTo(FpsRenderer.spriteColor(Color.RED, 3).getRGB());
		var whitePixels = 0;
		for (var y = 0; y < HEIGHT; y++) {
			for (var x = 0; x < WIDTH; x++) {
				var color = new Color(image.getRGB(x, y));
				if (color.getRed() > 120 && color.getGreen() > 120 && color.getBlue() > 120) {
					whitePixels++;
				}
			}
		}
		assertThat(whitePixels).isPositive();
	}

	@Test
	@DisplayName("Un fantôme effrayé est dessiné de la couleur donnée, avec une bouche et des yeux blancs")
	void scaredGhostIsDrawn() {
		var scared = new FpsRenderer.Sprite(3.5, 2.5, 0.28, 0, new Color(60, 90, 255), FpsRenderer.Kind.SCARED_GHOST);

		var image = paintWithSprites(Mazes.emptyRoom(5), List.of(scared));

		assertThat(image.getRGB(CENTER, HEIGHT / 2)).isEqualTo(FpsRenderer.spriteColor(scared.color(), 3).getRGB());
	}

	@Test
	@DisplayName("Un fantôme derrière un mur est entièrement caché")
	void ghostBehindAWallIsHidden() {
		var image = paintWithSprites(roomWithWallEastOf(1, 2), List.of(ghostAt(3.5, 2.5, FpsRenderer.Kind.GHOST)));

		for (var column = 0; column < WIDTH; column++) {
			assertThat(redPixelsInColumn(image, column)).isZero();
		}
	}

	@Test
	@DisplayName("Un fantôme à moitié derrière un mur n'est montré que du côté dégagé")
	void ghostPartlyBehindAWallIsHalfShown() {
		// le mur est à l'est de la case (1, 3) : il cache les colonnes de droite, pas celles de gauche
		var image = paintWithSprites(roomWithWallEastOf(1, 3), List.of(ghostAt(3.5, 3.5, FpsRenderer.Kind.GHOST)));

		assertThat(redPixelsInColumn(image, 75)).isPositive();
		assertThat(redPixelsInColumn(image, 85)).isZero();
	}

	@Test
	@DisplayName("Un objet lointain est plus sombre, mais jamais noir")
	void farSpriteIsDarkerButNotBlack() {
		var near = FpsRenderer.spriteColor(Color.RED, 1);
		var far = FpsRenderer.spriteColor(Color.RED, 7.9);

		assertThat(far.getRed()).isLessThan(near.getRed()).isPositive();
	}

	@Test
	@DisplayName("Collé contre un mur, le dessin ne plante pas")
	void drawingNextToAWallDoesNotFail() {
		var image = paintFrom(4.999);

		assertThat(wallPixelsInColumn(image, CENTER)).isEqualTo(HEIGHT);
	}
}
