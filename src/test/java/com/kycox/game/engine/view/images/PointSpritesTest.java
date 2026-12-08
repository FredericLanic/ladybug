package com.kycox.game.engine.view.images;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Gommes en billes : taille, lumière en haut à gauche, pulsation de la mégagomme, couleur du thème. */
class PointSpritesTest {

	private static int opaquePixels(BufferedImage image) {
		var count = 0;
		for (var y = 0; y < image.getHeight(); y++) {
			for (var x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) == 255) {
					count++;
				}
			}
		}
		return count;
	}

	private static int brightness(int argb) {
		return ((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255);
	}

	@Test
	@DisplayName("toutes les images ont la même taille, assez grande pour la mégagomme et son halo")
	void imagesHaveTheSameSizeAsTheOldCoins() {
		assertThat(PointSprites.gum().getWidth()).isEqualTo(PointSprites.SIZE);
		assertThat(PointSprites.megaGum(0).getHeight()).isEqualTo(PointSprites.SIZE);
		assertThat(PointSprites.reviver(Color.CYAN).getWidth()).isEqualTo(PointSprites.SIZE);
	}

	@Test
	@DisplayName("la mégagomme est plus grosse que la gomme, au plus petit comme au plus gros")
	void megaGumIsBiggerThanTheGum() {
		var gum = opaquePixels(PointSprites.gum());

		assertThat(opaquePixels(PointSprites.megaGum(0))).isGreaterThan(gum);
	}

	@Test
	@DisplayName("la mégagomme pulse : plus grosse à mi-parcours qu'au départ, et revient à sa taille")
	void megaGumPulses() {
		var small = opaquePixels(PointSprites.megaGum(0));
		var big = opaquePixels(PointSprites.megaGum(PointSprites.PULSE_MILLIS / 2));

		assertThat(big).isGreaterThan(small);
		assertThat(opaquePixels(PointSprites.megaGum(PointSprites.PULSE_MILLIS))).isEqualTo(small);
	}

	@Test
	@DisplayName("l'image de pulsation reste dans les bornes, même pour un temps négatif")
	void frameIndexStaysInBounds() {
		for (var millis = -2500L; millis < 2500; millis += 13) {
			assertThat(PointSprites.frameIndex(millis)).isBetween(0, PointSprites.PULSE_FRAMES - 1);
		}
	}

	@Test
	@DisplayName("la lumière vient du haut à gauche : la bille est plus claire en haut à gauche qu'en bas à droite")
	void lightComesFromTheTopLeft() {
		var mega = PointSprites.megaGum(PointSprites.PULSE_MILLIS / 2);

		assertThat(brightness(mega.getRGB(8, 8))).isGreaterThan(brightness(mega.getRGB(13, 13)));
	}

	@Test
	@DisplayName("le coin de l'image reste transparent")
	void cornersAreTransparent() {
		assertThat(PointSprites.gum().getRGB(0, 0) >>> 24).isZero();
		assertThat(PointSprites.reviver(Color.CYAN).getRGB(20, 20) >>> 24).isZero();
	}

	@Test
	@DisplayName("le point de régénération prend la couleur du thème et est gardé en mémoire")
	void reviverFollowsTheThemeColor() {
		var cyan = PointSprites.reviver(new Color(0x80FFFF));
		var pink = PointSprites.reviver(new Color(0xFF80C0));

		assertThat(PointSprites.reviver(new Color(0x80FFFF))).isSameAs(cyan);
		assertThat(cyan.getRGB(10, 10)).isNotEqualTo(pink.getRGB(10, 10));
		// le cyan a plus de bleu que de rouge au centre, le rose l'inverse
		assertThat(cyan.getRGB(10, 10) & 255).isGreaterThan((cyan.getRGB(10, 10) >> 16) & 255);
		assertThat((pink.getRGB(10, 10) >> 16) & 255).isGreaterThan(pink.getRGB(10, 10) & 255);
	}
}
