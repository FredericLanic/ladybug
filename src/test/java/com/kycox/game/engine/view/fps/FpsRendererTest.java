package com.kycox.game.engine.view.fps;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.testutil.Mazes;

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

	@Test
	@DisplayName("Collé contre un mur, le dessin ne plante pas")
	void drawingNextToAWallDoesNotFail() {
		var image = paintFrom(4.999);

		assertThat(wallPixelsInColumn(image, CENTER)).isEqualTo(HEIGHT);
	}
}
