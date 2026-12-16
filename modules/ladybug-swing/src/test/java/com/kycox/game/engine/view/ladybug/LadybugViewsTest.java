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

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import com.kycox.game.engine.view.images.GameImages;
import com.kycox.game.engine.view.images.LadybugImages;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.GameMainConstants;

/**
 * Vues de Ladybug (I17a) : l'animation de la bouche ({@link LadybugView}), l'agonie
 * ({@link LadybugDyingView}) et la rotation selon la direction ({@link LadybugCommun}).
 * Les méthodes {@code @PostConstruct}, appelées par Spring en jeu, sont appelées ici à la main.
 */
class LadybugViewsTest {

	private static GameProperties properties(boolean skin) {
		var properties = mock(GameProperties.class);
		when(properties.hasLadybugSkin()).thenReturn(skin);
		when(properties.hasSpritesVolume()).thenReturn(false);
		return properties;
	}

	/** Prépare une vue comme le ferait Spring : réglages injectés, puis {@code @PostConstruct}. */
	private static <T extends LadybugCommun> T prepared(T view, boolean skin, String... postConstructs) {
		ReflectionTestUtils.setField(view, LadybugCommun.class, "gameProperties", properties(skin), GameProperties.class);
		ReflectionTestUtils.invokeMethod(view, "initConvertPointToDegrees");
		for (var method : postConstructs) {
			ReflectionTestUtils.invokeMethod(view, method);
		}
		return view;
	}

	private static int[] pixels(Image image) {
		var copy = new BufferedImage(image.getWidth(null), image.getHeight(null), BufferedImage.TYPE_INT_ARGB);
		var graphics = copy.createGraphics();
		graphics.drawImage(image, 0, 0, null);
		graphics.dispose();
		return copy.getRGB(0, 0, copy.getWidth(), copy.getHeight(), null, 0, copy.getWidth());
	}

	@Test
	@DisplayName("Ladybug ouvre et ferme la bouche en cinq images, puis recommence")
	void mouthAnimationLoopsOverFiveImages() {
		var view = prepared(new LadybugView(), false, "initUpImages");
		List<Image> images = new ArrayList<>();
		for (var step = 0; step < 5; step++) {
			images.add(view.getBodyUpCurrent().getImage());
			view.doAction();
		}
		assertThat(view.getBodyUpCurrent().getImage()).isSameAs(images.get(0));
		assertThat(images).containsExactly(LadybugImages.LADYBUG_UP_FULL.getImage(),
		        LadybugImages.LADYBUG_UP_1.getImage(), LadybugImages.LADYBUG_UP_2.getImage(),
		        LadybugImages.LADYBUG_UP_1.getImage(), LadybugImages.LADYBUG_UP_FULL.getImage());
	}

	@Test
	@DisplayName("Au démarrage, Ladybug part de l'image bouche fermée et lance son minuteur")
	void initStartsFromFullImage() {
		var view = prepared(new LadybugView(), false, "init");
		assertThat(view.getBodyUpCurrent().getImage()).isSameAs(LadybugImages.LADYBUG_UP_FULL.getImage());
	}

	@Test
	@DisplayName("Chaque direction a son angle : gauche, droite, haut et bas donnent des dessins différents")
	void eachDirectionIsRotated() {
		var view = prepared(new LadybugView(), false, "initUpImages");
		view.doAction(); // bouche ouverte : l'image n'est pas symétrique
		var up = Arrays.toString(pixels(view.getImage(GameMainConstants.POINT_UP)));
		assertThat(Arrays.toString(pixels(view.getImage(GameMainConstants.POINT_ZERO)))).isEqualTo(up);
		assertThat(List.of(up, Arrays.toString(pixels(view.getImage(GameMainConstants.POINT_LEFT))),
		        Arrays.toString(pixels(view.getImage(GameMainConstants.POINT_RIGHT))),
		        Arrays.toString(pixels(view.getImage(GameMainConstants.POINT_DOWN))))).doesNotHaveDuplicates();
	}

	@Test
	@DisplayName("La vue fixe (écran de présentation) tient compte du skin")
	void staticViewFollowsSkin() {
		var plain = prepared(new LadybugView(), false, "initUpImages").getStaticView();
		var withSkin = prepared(new LadybugView(), true, "initUpImages").getStaticView();
		assertThat(plain.getWidth(null)).isEqualTo(LadybugImages.LADYBUG_UP_2.getImage().getWidth(null));
		assertThat(pixels(withSkin)).isNotEqualTo(pixels(plain));
	}

	@ParameterizedTest
	@ValueSource(longs = { 1520, 3040 })
	@DisplayName("Agonie : les dix images se répartissent sur la durée du son, puis plus rien")
	void dyingImagesSpreadOverTheWholeSound(long duration) {
		var view = prepared(new LadybugDyingView(), false, "init", "initUpDirection");
		List<Image> images = new ArrayList<>();
		for (var beat = 1; beat * GameMainConstants.PACE <= duration; beat++) {
			view.inProgress(duration);
			view.getImage(GameMainConstants.POINT_UP);
			var image = view.getBodyUpCurrent().getImage();
			if (images.isEmpty() || images.getLast() != image) {
				images.add(image);
			}
		}
		assertThat(images).containsExactly(LadybugImages.LADYBUG_UP_FULL.getImage(),
		        LadybugImages.LADYBUG_UP_1.getImage(), LadybugImages.LADYBUG_UP_2.getImage(),
		        LadybugImages.LADYBUG_UP_3.getImage(), LadybugImages.LADYBUG_UP_4.getImage(),
		        LadybugImages.LADYBUG_UP_5.getImage(), LadybugImages.LADYBUG_UP_6.getImage(),
		        LadybugImages.LADYBUG_UP_7.getImage(), LadybugImages.LADYBUG_UP_8.getImage(),
		        LadybugImages.LADYBUG_UP_9.getImage(), GameImages.EMPTY.getImage());
	}

	@Test
	@DisplayName("Agonie sans durée : l'image vide tout de suite")
	void dyingWithoutDurationIsEmpty() {
		var view = prepared(new LadybugDyingView(), false, "init", "initUpDirection");
		view.inProgress(0);
		view.getImage(GameMainConstants.POINT_UP);
		assertThat(view.getBodyUpCurrent().getImage()).isSameAs(GameImages.EMPTY.getImage());
	}
}
