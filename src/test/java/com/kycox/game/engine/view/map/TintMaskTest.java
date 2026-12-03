package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Le masque de teinte d'une porte : la teinte ne se pose que là où la tuile se voit vraiment (étape 7 bis.1). */
class TintMaskTest {
	private static final Color TINT = new Color(200, 100, 50);

	/** Une tuile de 3×3 pixels, tous de la même couleur et de la même opacité. */
	private static BufferedImage tileOf(int grey, int alpha) {
		var tile = new BufferedImage(3, 3, BufferedImage.TYPE_INT_ARGB);
		for (var y = 0; y < 3; y++) {
			for (var x = 0; x < 3; x++) {
				tile.setRGB(x, y, alpha << 24 | grey << 16 | grey << 8 | grey);
			}
		}
		return tile;
	}

	private static int coverageOf(BufferedImage mask) {
		return mask.getRGB(1, 1) >>> 24;
	}

	@Test
	@DisplayName("Le masque a la taille de la tuile")
	void maskHasTheSizeOfTheTile() {
		var tile = new BufferedImage(5, 7, BufferedImage.TYPE_INT_ARGB);

		var mask = DoorPainter.tintMask(tile, TINT);

		assertThat(mask.getWidth()).isEqualTo(5);
		assertThat(mask.getHeight()).isEqualTo(7);
	}

	@Test
	@DisplayName("Chaque pixel du masque a la couleur de la teinte, quelle que soit sa couverture")
	void everyPixelHasTheTintColour() {
		var mask = DoorPainter.tintMask(tileOf(180, 255), TINT);

		assertThat(mask.getRGB(0, 0) & 0xFFFFFF).isEqualTo(TINT.getRGB() & 0xFFFFFF);
		assertThat(mask.getRGB(2, 2) & 0xFFFFFF).isEqualTo(TINT.getRGB() & 0xFFFFFF);
	}

	@Test
	@DisplayName("Une tuile noire opaque n'est pas teintée")
	void blackOpaqueIsNotTinted() {
		assertThat(coverageOf(DoorPainter.tintMask(tileOf(0, 255), TINT))).isZero();
	}

	@Test
	@DisplayName("Une tuile transparente n'est pas teintée, même claire")
	void transparentIsNotTinted() {
		assertThat(coverageOf(DoorPainter.tintMask(tileOf(255, 0), TINT))).isZero();
	}

	@Test
	@DisplayName("Une tuile claire et opaque reçoit toute la teinte")
	void lightOpaqueIsFullyTinted() {
		assertThat(coverageOf(DoorPainter.tintMask(tileOf(255, 255), TINT))).isEqualTo(255);
		assertThat(coverageOf(DoorPainter.tintMask(tileOf(140, 255), TINT))).isEqualTo(255);
	}

	@ParameterizedTest(name = "gris {0} opaque : couverture {1}")
	@CsvSource({ "0,0", "40,0", "70,0", "105,128", "140,255", "200,255" })
	@DisplayName("La couverture monte de 0 à 255 entre les seuils 70 et 140")
	void coverageRampsBetweenTheThresholds(int grey, int expected) {
		assertThat(coverageOf(DoorPainter.tintMask(tileOf(grey, 255), TINT))).isCloseTo(expected,
		        org.assertj.core.data.Offset.offset(1));
	}

	@Test
	@DisplayName("Un pixel clair mais presque transparent (bord adouci) se voit sombre : pas de teinte")
	void lightButNearlyTransparentIsTreatedAsDark() {
		// 255 × 60 / 255 = 60 de luminosité vue, sous le seuil de 70
		assertThat(coverageOf(DoorPainter.tintMask(tileOf(255, 60), TINT))).isZero();
	}

	@Test
	@DisplayName("Une même couleur reçoit moins de teinte quand elle est plus transparente")
	void moreTransparentMeansLessTint() {
		var opaque = coverageOf(DoorPainter.tintMask(tileOf(200, 255), TINT));
		var half = coverageOf(DoorPainter.tintMask(tileOf(200, 128), TINT));
		var faint = coverageOf(DoorPainter.tintMask(tileOf(200, 70), TINT));

		assertThat(opaque).isGreaterThan(half);
		assertThat(half).isGreaterThan(faint);
	}

	@Test
	@DisplayName("La luminosité est celle du canal le plus clair : un rouge pur compte comme du clair")
	void brightestChannelDecides() {
		var tile = new BufferedImage(3, 3, BufferedImage.TYPE_INT_ARGB);
		for (var y = 0; y < 3; y++) {
			for (var x = 0; x < 3; x++) {
				tile.setRGB(x, y, 0xFF000000 | 200 << 16); // rouge 200, vert et bleu à 0
			}
		}

		assertThat(coverageOf(DoorPainter.tintMask(tile, TINT))).isEqualTo(255);
	}

	@Test
	@DisplayName("Le masque est calculé pixel par pixel : un noir au milieu de pierres reste sans teinte")
	void perPixel() {
		var tile = tileOf(200, 255);
		tile.setRGB(1, 1, 0xFF000000);

		var mask = DoorPainter.tintMask(tile, TINT);

		assertThat(mask.getRGB(1, 1) >>> 24).isZero();
		assertThat(mask.getRGB(0, 0) >>> 24).isEqualTo(255);
		assertThat(mask.getRGB(2, 2) >>> 24).isEqualTo(255);
	}

	@Test
	@DisplayName("La tuile d'origine n'est pas modifiée")
	void tileIsNotModified() {
		var tile = tileOf(120, 200);
		var before = tile.getRGB(1, 1);

		DoorPainter.tintMask(tile, TINT);

		assertThat(tile.getRGB(1, 1)).isEqualTo(before);
	}
}
