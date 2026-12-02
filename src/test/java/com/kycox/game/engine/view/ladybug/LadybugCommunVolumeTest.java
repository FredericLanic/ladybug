package com.kycox.game.engine.view.ladybug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Image;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.ladybug.LadybugImages;
import com.kycox.game.engine.view.body.BodyImg;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.ImageUtils;

/**
 * Ladybug en boule : l'éclairage est posé sur l'image « vers le haut » avant la
 * rotation, skin compris ; la propriété {@code sprites.volume} le coupe.
 */
class LadybugCommunVolumeTest {

	/** Une Ladybug sans minuterie : seules les images et les angles nous intéressent. */
	private static final class TestLadybug extends LadybugCommun {
		TestLadybug() {
			addConvertPointToDegrees(GameMainConstants.POINT_UP, 0);
			addConvertPointToDegrees(GameMainConstants.POINT_RIGHT, -90);
			setBodyUpCurrent(new BodyImg(LadybugImages.LADYBUG_UP_FULL.getImage()));
		}
	}

	private static TestLadybug ladybug(boolean volume, boolean skin) {
		var properties = mock(GameProperties.class);
		when(properties.hasSpritesVolume()).thenReturn(volume);
		when(properties.hasLadybugSkin()).thenReturn(skin);
		var ladybug = new TestLadybug();
		ReflectionTestUtils.setField(ladybug, "gameProperties", properties);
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
	@DisplayName("le dos de la tête (bas à gauche) est plus clair que l'avant quand Ladybug regarde vers le haut")
	void backOfTheHeadIsLit() {
		var image = (BufferedImage) ladybug(true, false).getImage(GameMainConstants.POINT_UP);

		assertThat(brightness(image.getRGB(14, 32))).isGreaterThan(brightness(image.getRGB(32, 14)));
	}

	@Test
	@DisplayName("l'éclairage est posé avant la rotation : le reflet tourne avec la tête")
	void lightIsRotatedWithTheHead() {
		var ladybug = ladybug(true, false);

		var up = ladybug.getImage(GameMainConstants.POINT_UP);
		var right = ladybug.getImage(GameMainConstants.POINT_RIGHT);

		assertSamePixels(right, ImageUtils.rotateImage(up, -90));
	}

	@Test
	@DisplayName("sans volume (sprites.volume = 0), Ladybug garde l'image plate d'origine")
	void flatWhenVolumeIsOff() {
		var flat = ladybug(false, false).getImage(GameMainConstants.POINT_UP);

		assertSamePixels(flat, ImageUtils.rotateImage(LadybugImages.LADYBUG_UP_FULL.getImage(), 0));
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
		var lit = (BufferedImage) ladybug(true, false).getStaticView();
		var flat = (BufferedImage) ladybug(false, false).getStaticView();

		assertThat(brightness(lit.getRGB(14, 28))).isNotEqualTo(brightness(flat.getRGB(14, 28)));
	}
}
