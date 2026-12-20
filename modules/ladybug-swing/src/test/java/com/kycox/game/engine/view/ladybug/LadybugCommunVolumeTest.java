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
package com.kycox.game.engine.view.ladybug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.view.images.ImageUtils;
import com.kycox.game.engine.view.images.LadybugImages;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.GameMainConstants;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.awt.Image;
import java.awt.image.BufferedImage;

/**
 * Ladybug en boule : l'éclairage est posé après la rotation (lumière fixe
 * en haut à gauche), skin compris ; la propriété {@code sprites.volume} le coupe.
 */
class LadybugCommunVolumeTest {

	/** Une Ladybug sans minuterie : seules les images et les angles nous intéressent. */
	private static final class TestLadybug extends LadybugCommun {
		private static final Image UP = LadybugImages.LADYBUG_UP_FULL.getImage(LadybugColor.BLUE);

		TestLadybug(GameProperties properties) {
			super(properties);
		}

		Image getImage(com.kycox.game.tools.Position direction) {
			return dressed(UP, direction);
		}
	}

	private static TestLadybug ladybug(boolean volume, boolean skin) {
		var properties = mock(GameProperties.class);
		when(properties.hasSpritesVolume()).thenReturn(volume);
		when(properties.hasLadybugSkin()).thenReturn(skin);
		var ladybug = new TestLadybug(properties);
		ReflectionTestUtils.invokeMethod(ladybug, "initConvertPointToDegrees");
		return ladybug;
	}

	private static void assertSamePixels(Image actual, Image expected) {
		var a = (BufferedImage) actual;
		var e = (BufferedImage) expected;
		assertThat(a.getWidth()).isEqualTo(e.getWidth());
		assertThat(a.getHeight()).isEqualTo(e.getHeight());
		for (var y = 0; y < a.getHeight(); y++) {
			for (var x = 0; x < a.getWidth(); x++) {
				assertThat(a.getRGB(x, y)).as("pixel %d,%d", x, y).isEqualTo(e.getRGB(x, y));
			}
		}
	}

	private static int brightness(int argb) {
		return ((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255);
	}

	@Test
	@DisplayName("quelle que soit la direction, le haut à gauche est plus clair que le bas à droite")
	void shadowIsAlwaysOnTheSameSide() {
		for (var direction : new com.kycox.game.tools.Position[] { GameMainConstants.POINT_UP,
		        GameMainConstants.POINT_RIGHT }) {
			var image = (BufferedImage) ladybug(true, false).getImage(direction);

			assertThat(brightness(image.getRGB(14, 14))).as("direction %s", direction)
			        .isGreaterThan(brightness(image.getRGB(32, 32)));
		}
	}

	@Test
	@DisplayName("l'éclairage est posé après la rotation : la lumière ne tourne pas avec la tête")
	void lightIsNotRotatedWithTheHead() {
		var ladybug = ladybug(true, false);

		var right = ladybug.getImage(GameMainConstants.POINT_RIGHT);

		assertSamePixels(right, BallLighting.apply(
		        ImageUtils.rotateImage(LadybugImages.LADYBUG_UP_FULL.getImage(LadybugColor.BLUE), -90)));
	}

	@Test
	@DisplayName("sans volume (sprites.volume = 0), Ladybug garde l'image plate d'origine")
	void flatWhenVolumeIsOff() {
		var flat = ladybug(false, false).getImage(GameMainConstants.POINT_UP);

		assertSamePixels(flat, ImageUtils.rotateImage(LadybugImages.LADYBUG_UP_FULL.getImage(LadybugColor.BLUE), 0));
	}

	@Test
	@DisplayName("avec le skin, le logo est éclairé avec la boule et l'image garde sa taille")
	void skinIsLitToo() {
		var withSkin = (BufferedImage) ladybug(true, true).getImage(GameMainConstants.POINT_UP);
		var withoutSkin = (BufferedImage) ladybug(true, false).getImage(GameMainConstants.POINT_UP);

		assertThat(withSkin.getWidth()).isEqualTo(withoutSkin.getWidth());
		assertThat(withSkin.getHeight()).isEqualTo(withoutSkin.getHeight());
		var different = false;
		for (var y = 0; y < withSkin.getHeight() && !different; y++) {
			for (var x = 0; x < withSkin.getWidth() && !different; x++) {
				different = withSkin.getRGB(x, y) != withoutSkin.getRGB(x, y);
			}
		}
		assertThat(different).isTrue();
	}

	@Test
	@DisplayName("l'image fixe (getStaticView) est éclairée aussi")
	void staticViewIsLit() {
		var lit = (BufferedImage) ladybug(true, false).getStaticView(LadybugColor.BLUE);
		var flat = (BufferedImage) ladybug(false, false).getStaticView(LadybugColor.BLUE);

		assertThat(brightness(lit.getRGB(14, 28))).isNotEqualTo(brightness(flat.getRGB(14, 28)));
	}
}
