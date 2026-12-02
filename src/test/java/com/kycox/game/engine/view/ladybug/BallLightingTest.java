package com.kycox.game.engine.view.ladybug;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Éclairage de Ladybug en boule : la lumière vient du haut à gauche (comme les fantômes), ne touche
 * que les pixels opaques et ne dépend pas de la forme de l'image.
 */
class BallLightingTest {
	private static final Color BLUE = new Color(50, 80, 160);
	private static final int SIZE = 46;

	/** Une boule pleine bleue sur fond transparent. */
	private static BufferedImage fullBall() {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		g2d.setColor(BLUE);
		g2d.fillOval(0, 0, SIZE, SIZE);
		g2d.dispose();
		return image;
	}

	private static BufferedImage lit(BufferedImage image) {
		return (BufferedImage) BallLighting.apply(image);
	}

	private static int brightness(int argb) {
		return ((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255);
	}

	@Test
	@DisplayName("le haut à gauche est plus clair que le bas à droite")
	void lightComesFromTheBack() {
		var result = lit(fullBall());

		assertThat(brightness(result.getRGB(14, 14))).isGreaterThan(brightness(result.getRGB(32, 32)));
	}

	@Test
	@DisplayName("un reflet blanc apparaît près du point de lumière")
	void hasAHighlight() {
		var result = lit(fullBall());

		assertThat(brightness(result.getRGB(17, 17))).isGreaterThan(brightness(BLUE.getRGB()));
	}

	@Test
	@DisplayName("les pixels transparents restent transparents")
	void transparentPixelsAreUntouched() {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		image.setRGB(20, 20, BLUE.getRGB());

		var result = lit(image);

		assertThat(result.getRGB(0, 0) >>> 24).isZero();
		assertThat(result.getRGB(10, 30) >>> 24).isZero();
		assertThat(result.getRGB(20, 20) >>> 24).isEqualTo(255);
	}

	@Test
	@DisplayName("la bouche (pixels retirés) ne change pas l'éclairage des autres pixels")
	void mouthDoesNotChangeTheLightOfOtherPixels() {
		var full = fullBall();
		var withMouth = fullBall();
		for (var y = 0; y < 23; y++) {
			for (var x = 18; x < 28; x++) {
				withMouth.setRGB(x, y, 0);
			}
		}

		assertThat(lit(withMouth).getRGB(35, 35)).isEqualTo(lit(full).getRGB(35, 35));
	}

	@Test
	@DisplayName("un liseré sombre borde la bouche, mais pas le contour de la boule")
	void mouthEdgeIsDarkened() {
		var withMouth = fullBall();
		for (var y = 0; y < 23; y++) {
			for (var x = 18; x < 28; x++) {
				withMouth.setRGB(x, y, 0);
			}
		}

		var lit = lit(withMouth);
		var reference = lit(fullBall());

		// pixel collé à la bouche (x = 28) : plus sombre qu'avec la boule pleine
		assertThat(brightness(lit.getRGB(28, 12))).isLessThan(brightness(reference.getRGB(28, 12)));
		// deux pixels plus loin : inchangé
		assertThat(lit.getRGB(31, 12)).isEqualTo(reference.getRGB(31, 12));
		// contour extérieur de la boule : inchangé
		assertThat(lit.getRGB(1, 23)).isEqualTo(reference.getRGB(1, 23));
	}

	@Test
	@DisplayName("l'image reçue n'est pas modifiée")
	void inputImageIsUntouched() {
		var image = fullBall();
		var before = image.getRGB(14, 32);

		lit(image);

		assertThat(image.getRGB(14, 32)).isEqualTo(before);
	}

	@Test
	@DisplayName("une image de 45 px (rotation arrondie) est éclairée aussi")
	void worksOnOtherSizes() {
		var image = new BufferedImage(45, 45, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		g2d.setColor(BLUE);
		g2d.fillOval(0, 0, 45, 45);
		g2d.dispose();

		var result = lit(image);

		assertThat(brightness(result.getRGB(13, 13))).isGreaterThan(brightness(result.getRGB(31, 31)));
	}
}
