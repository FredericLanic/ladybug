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
package com.kycox.game.engine.view.images;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Outils d'images (étape 3.5.5) : redimensionner, superposer, pivoter.
 */
class ImageUtilsTest {

	private static BufferedImage image(int width, int height, Color color) {
		var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		g.setColor(color);
		g.fillRect(0, 0, width, height);
		g.dispose();
		return image;
	}

	@Test
	void resizeGivesTheRequestedSize() {
		var resized = (BufferedImage) ImageUtils.resizeImage(image(48, 48, Color.RED), 18, 30);

		assertThat(resized.getWidth()).isEqualTo(18);
		assertThat(resized.getHeight()).isEqualTo(30);
		assertThat(new Color(resized.getRGB(9, 15))).isEqualTo(Color.RED);
	}

	@Test
	void appendDrawsTheSecondImageOverTheFirst() {
		var top = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
		top.setRGB(1, 1, Color.BLUE.getRGB());

		var merged = (BufferedImage) ImageUtils.appendImages(image(4, 4, Color.RED), top);

		assertThat(merged.getWidth()).isEqualTo(4);
		assertThat(new Color(merged.getRGB(1, 1))).isEqualTo(Color.BLUE);
		assertThat(new Color(merged.getRGB(3, 3))).isEqualTo(Color.RED);
	}

	@Test
	void rotateAQuarterTurnSwapsWidthAndHeight() {
		var source = image(4, 2, Color.GREEN);

		var rotated = (BufferedImage) ImageUtils.rotateImage(source, 90);

		assertThat(rotated.getWidth()).isEqualTo(2);
		assertThat(rotated.getHeight()).isEqualTo(4);
		assertThat(new Color(rotated.getRGB(1, 2), true).getAlpha()).isPositive();
	}

	@Test
	void rotateAHalfTurnKeepsTheSizeAndMovesThePixels() {
		var source = image(3, 3, Color.RED);
		source.setRGB(0, 0, Color.BLUE.getRGB());

		var rotated = (BufferedImage) ImageUtils.rotateImage(source, 180);

		assertThat(rotated.getWidth()).isEqualTo(3);
		assertThat(new Color(rotated.getRGB(2, 2))).isEqualTo(Color.BLUE);
		assertThat(new Color(rotated.getRGB(0, 0))).isEqualTo(Color.RED);
	}

	/**
	 * Golden master : la rotation du vrai sprite de Ladybug garde exactement les
	 * pixels obtenus avant le refactoring (étape C). Un seul pixel déplacé change
	 * l'empreinte.
	 */
	@ParameterizedTest(name = "rotation de {0} degrés")
	@CsvSource({ "0, 46, 46, 881255041", "90, 46, 46, -1831853439", "-90, 46, 46, -1151083391",
	        "180, 46, 46, -822961023", "45, 65, 65, 1419451733" })
	@DisplayName("la rotation du sprite de Ladybug garde exactement ses pixels")
	void rotationKeepsEveryPixelOfTheLadybugSprite(int angle, int width, int height, int fingerprint) {
		var rotated = (BufferedImage) ImageUtils.rotateImage(LadybugImages.LADYBUG_UP_FULL.getImage(com.kycox.game.body.ladybug.LadybugColor.BLUE), angle);

		assertThat(rotated.getWidth()).isEqualTo(width);
		assertThat(rotated.getHeight()).isEqualTo(height);
		assertThat(fingerprintOf(rotated)).isEqualTo(fingerprint);
	}

	private static int fingerprintOf(BufferedImage image) {
		var width = image.getWidth();
		return Arrays.hashCode(image.getRGB(0, 0, width, image.getHeight(), null, 0, width));
	}
}
