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
package com.kycox.game.engine.view.intro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.presentation.intro.IntroTimeline;
import com.kycox.game.presentation.intro.LadybugRun;

/**
 * L'image de l'intro : les couleurs lues à des endroits connus du logo. L'image a la taille de la scène : un pixel par
 * unité.
 */
class IntroSceneTest {
	private static final int WIDTH = 1000;
	private static final int HEIGHT = 735;
	/** Le coin de l'image, en unités du logo. */
	private static final int LEFT = 512 - WIDTH / 2;
	private static final double TOP = 523 - HEIGHT / 2.0;

	private static final long LOGO_READY = 1300;
	private static final long SECOND_CROSSING = 3000;
	private static final long LOGO_ALL_BLUE = 6400;

	private static final int WHITE = Color.WHITE.getRGB();
	private static final int INK = StudioLogo.INK.getRGB();
	private static final int FULL_BLUE = 0xFF3D7EFF;
	private static final int LADYBUG = Color.RED.getRGB();

	private static BufferedImage sceneAt(long time) {
		var ball = new BufferedImage(46, 46, BufferedImage.TYPE_INT_ARGB);
		IntStream.range(0, 46 * 46).forEach(i -> ball.setRGB(i % 46, i / 46, LADYBUG));
		var ladybug = mock(LadybugView.class);
		when(ladybug.getChompingImage(anyInt(), any(), any())).thenReturn(ball);
		var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
		var graphics = image.createGraphics();
		new IntroScene(ladybug).draw(graphics, time, WIDTH, HEIGHT);
		graphics.dispose();
		return image;
	}

	private static int colorAt(BufferedImage image, double logoX, double logoY) {
		return image.getRGB((int) (logoX - LEFT), (int) (logoY - TOP));
	}

	@Test
	@DisplayName("Tout commence par un écran blanc")
	void itStartsWhite() {
		var pixels = sceneAt(0).getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);

		assertThat(pixels).containsOnly(WHITE);
	}

	@Test
	@DisplayName("Avant Ladybug : le logo et le nom sont là, les chemins sont blancs et le « i » n'a pas de point")
	void theLogoIsBlackOnWhite() {
		var image = sceneAt(LOGO_READY);

		assertThat(colorAt(image, 220, 445)).as("le C").isEqualTo(INK);
		assertThat(colorAt(image, 740, 230)).as("le K").isEqualTo(INK);
		assertThat(colorAt(image, 450, 400)).as("la pièce centrale").isEqualTo(INK);
		assertThat(colorAt(image, 559, 790)).as("le pied du « i »").isEqualTo(INK);
		assertThat(colorAt(image, 264, 445)).as("le chemin du C").isEqualTo(WHITE);
		assertThat(colorAt(image, 559, 742)).as("la place du point").isEqualTo(WHITE);
	}

	@Test
	@DisplayName("Le bleu suit Ladybug : foncé où elle est passée, rien où elle n'est pas allée")
	void theBlueFollowsLadybug() {
		var image = sceneAt(SECOND_CROSSING);

		assertThat(colorAt(image, 264, 445)).as("le chemin du C").isEqualTo(FULL_BLUE);
		assertThat(colorAt(image, 672, 580)).as("le bas du K").isEqualTo(WHITE);
		assertThat(colorAt(image, 672, 311)).as("le haut du K").isEqualTo(WHITE);
	}

	@ParameterizedTest(name = "en ({0}, {1})")
	@CsvSource({ "264, 445", "501, 300", "501, 590", "540, 350", "540, 541", "345, 445", "395, 445", "425, 445",
	        "432, 375", "522, 410", "480, 444", "550, 484", "672, 580", "672, 311", "709, 262", "709, 628" })
	@DisplayName("À la fin, tous les chemins sont bleus, même ceux que Ladybug n'a pas pris")
	void everyLaneEndsBlue(double x, double y) {
		assertThat(colorAt(sceneAt(LOGO_ALL_BLUE), x, y)).isEqualTo(FULL_BLUE);
	}

	@Test
	@DisplayName("Au centre du logo, il ne reste aucun éclat blanc")
	void noWhiteSpeckIsLeft() {
		var center = sceneAt(LOGO_ALL_BLUE).getRGB(330 - LEFT, (int) (340 - TOP), 230, 210, null, 0, 230);

		assertThat(center).doesNotContain(WHITE);
	}

	@Test
	@DisplayName("Sur le noir du K, un liseré blanc détache Ladybug")
	void aHaloSetsLadybugApart() {
		var ladybug = LadybugRun.poseAt(IntroTimeline.LOGO_LEFT + 60).orElseThrow();
		var image = sceneAt(IntroTimeline.LOGO_LEFT + 60);

		assertThat(colorAt(image, ladybug.x() + ladybug.radius() + 1, ladybug.y())).isEqualTo(WHITE);
	}

	@Test
	@DisplayName("Le bleu ne déborde pas du logo, et Ladybug est le point du « i »")
	void theBlueStaysInsideTheLogo() {
		var image = sceneAt(LOGO_ALL_BLUE);

		assertThat(colorAt(image, 575, 330)).as("entre le C et le K, en haut").isEqualTo(WHITE);
		assertThat(colorAt(image, 575, 560)).as("entre le C et le K, en bas").isEqualTo(WHITE);
		assertThat(colorAt(image, 559, 742)).as("le point du « i »").isEqualTo(LADYBUG);
	}

	@Test
	@DisplayName("Tout finit au noir, comme le menu")
	void itEndsBlack() {
		var pixels = sceneAt(IntroTimeline.END).getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);

		assertThat(pixels).containsOnly(Color.BLACK.getRGB());
	}
}
