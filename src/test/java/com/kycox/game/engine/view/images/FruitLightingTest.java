package com.kycox.game.engine.view.images;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Éclairage des fruits : la lumière vient du haut à gauche (comme Ladybug et les fantômes), suit la
 * silhouette du fruit et laisse le fond transparent.
 */
class FruitLightingTest {
	private static final Color RED = new Color(200, 40, 50);
	private static final int SIZE = 46;

	/** Un disque rouge de 24 px au centre d'une image transparente (comme une pomme). */
	private static BufferedImage disc() {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		g2d.setColor(RED);
		g2d.fillOval(11, 11, 24, 24);
		g2d.dispose();
		return image;
	}

	private static BufferedImage lit(BufferedImage image) {
		return (BufferedImage) FruitLighting.apply(image);
	}

	private static int brightness(int argb) {
		return ((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255);
	}

	@Test
	@DisplayName("le haut à gauche du fruit est plus clair que le bas à droite")
	void lightComesFromTheTopLeft() {
		var result = lit(disc());

		assertThat(brightness(result.getRGB(16, 16))).isGreaterThan(brightness(result.getRGB(30, 30)));
	}

	@Test
	@DisplayName("les pixels transparents restent transparents")
	void transparentPixelsAreUntouched() {
		var result = lit(disc());

		assertThat(result.getRGB(1, 1) >>> 24).isZero();
		assertThat(result.getRGB(44, 44) >>> 24).isZero();
		assertThat(result.getRGB(23, 23) >>> 24).isEqualTo(255);
	}

	@Test
	@DisplayName("l'image reçue n'est pas modifiée")
	void inputImageIsUntouched() {
		var image = disc();
		var before = image.getRGB(16, 16);

		lit(image);

		assertThat(image.getRGB(16, 16)).isEqualTo(before);
	}

	@Test
	@DisplayName("le fruit éclairé garde la taille de l'image")
	void sizeIsKept() {
		var result = lit(disc());

		assertThat(result.getWidth()).isEqualTo(SIZE);
		assertThat(result.getHeight()).isEqualTo(SIZE);
	}
}
