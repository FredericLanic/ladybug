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
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.view.images.ImageUtils;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.Position;
import com.kycox.game.engine.view.images.GameImages;
import com.kycox.game.engine.view.images.LadybugImages;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.GameMainConstants;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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

	/** Prépare une vue comme le ferait Spring : réglages passés au constructeur, puis {@code @PostConstruct}. */
	private static <T extends LadybugCommun> T prepared(T view, String... postConstructs) {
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

	private static final Position UP = GameMainConstants.POINT_UP;

	private static LadybugSnapshot dying(String name, LadybugColor color, long duration) {
		return new LadybugSnapshot(name, color, UP, UP, UP, LadybugStatus.DYING, 3, false, 0, false, false, duration,
		        false);
	}

	private static int[] drawn(LadybugImages frame, LadybugColor color) {
		return pixels(ImageUtils.rotateImage(frame.getImage(color), 0));
	}

	@Test
	@DisplayName("Ladybug ouvre et ferme la bouche en cinq images, puis recommence")
	void mouthAnimationLoopsOverFiveImages() {
		var view = prepared(new LadybugView(properties(false)));
		List<LadybugImages> frames = new ArrayList<>();
		for (var step = 0; step < 5; step++) {
			frames.add(view.currentFrame());
			view.doAction();
		}
		assertThat(view.currentFrame()).isEqualTo(frames.getFirst());
		assertThat(frames).containsExactly(LadybugImages.LADYBUG_UP_FULL, LadybugImages.LADYBUG_UP_1,
		        LadybugImages.LADYBUG_UP_2, LadybugImages.LADYBUG_UP_1, LadybugImages.LADYBUG_UP_FULL);
	}

	@Test
	@DisplayName("la poursuite du menu compte quatre images de bouche : fermée, entrouverte, ouverte, entrouverte")
	void menuChaseMouthHasFourFrames() {
		var view = prepared(new LadybugView(properties(false)));

		var frames = List.of(LadybugImages.LADYBUG_UP_FULL, LadybugImages.LADYBUG_UP_1, LadybugImages.LADYBUG_UP_2,
		        LadybugImages.LADYBUG_UP_1);
		for (var index = 0; index < frames.size(); index++) {
			assertThat(pixels(view.getChompingImage(index, UP, LadybugColor.RED)))
			        .isEqualTo(drawn(frames.get(index), LadybugColor.RED));
		}
	}

	@Test
	@DisplayName("Au démarrage, Ladybug part de l'image bouche fermée et lance son minuteur")
	void initStartsFromFullImage() {
		var view = prepared(new LadybugView(properties(false)), "init");
		assertThat(view.currentFrame()).isEqualTo(LadybugImages.LADYBUG_UP_FULL);
	}

	@ParameterizedTest
	@EnumSource(LadybugColor.class)
	@DisplayName("chaque couleur a ses dix images, toutes différentes de celles des autres couleurs")
	void everyColorHasItsImages(LadybugColor color) {
		var other = color == LadybugColor.BLUE ? LadybugColor.RED : LadybugColor.BLUE;
		for (var frame : LadybugImages.values()) {
			assertThat(frame.getImage(color).getWidth(null)).isPositive();
		}
		assertThat(drawn(LadybugImages.LADYBUG_UP_2, color))
		        .isNotEqualTo(drawn(LadybugImages.LADYBUG_UP_2, other));
	}

	@Test
	@DisplayName("Chaque direction a son angle : gauche, droite, haut et bas donnent des dessins différents")
	void eachDirectionIsRotated() {
		var view = prepared(new LadybugView(properties(false)));
		view.doAction(); // bouche ouverte : l'image n'est pas symétrique
		var drawings = List.of(UP, GameMainConstants.POINT_LEFT, GameMainConstants.POINT_RIGHT,
		        GameMainConstants.POINT_DOWN).stream()
		        .map(direction -> Arrays.toString(pixels(view.getImage(direction, LadybugColor.BLUE)))).toList();

		assertThat(drawings).doesNotHaveDuplicates();
		assertThat(Arrays.toString(pixels(view.getImage(GameMainConstants.POINT_ZERO, LadybugColor.BLUE))))
		        .isEqualTo(drawings.getFirst());
	}

	@Test
	@DisplayName("La vue fixe (bandeau des vies) tient compte du skin")
	void staticViewFollowsSkin() {
		var plain = prepared(new LadybugView(properties(false))).getStaticView(LadybugColor.GREEN);
		var withSkin = prepared(new LadybugView(properties(true))).getStaticView(LadybugColor.GREEN);
		assertThat(plain.getWidth(null))
		        .isEqualTo(LadybugImages.LADYBUG_UP_2.getImage(LadybugColor.GREEN).getWidth(null));
		assertThat(pixels(withSkin)).isNotEqualTo(pixels(plain));
	}

	@ParameterizedTest
	@ValueSource(longs = { 1520, 3040 })
	@DisplayName("Agonie : les dix images se répartissent sur la durée du son, puis plus rien")
	void dyingImagesSpreadOverTheWholeSound(long duration) {
		var view = prepared(new LadybugDyingView(properties(false)));
		List<String> drawings = new ArrayList<>();
		for (var beat = 1; beat * GameMainConstants.PACE <= duration; beat++) {
			var drawing = Arrays.toString(pixels(view.nextImage(dying("Cox", LadybugColor.RED, duration))));
			if (drawings.isEmpty() || !drawings.getLast().equals(drawing)) {
				drawings.add(drawing);
			}
		}
		assertThat(drawings).hasSize(11).startsWith(
		        Arrays.toString(drawn(LadybugImages.LADYBUG_UP_FULL, LadybugColor.RED))).endsWith(
		                Arrays.toString(pixels(ImageUtils.rotateImage(GameImages.EMPTY.getImage(), 0))));
	}

	@Test
	@DisplayName("chaque Ladybug a sa propre agonie, qui repart du début après oubli")
	void eachLadybugHasItsOwnAgony() {
		var view = prepared(new LadybugDyingView(properties(false)));
		var cox = dying("Cox", LadybugColor.BLUE, 400);
		var first = pixels(view.nextImage(cox));
		for (var beat = 0; beat < 5; beat++) {
			view.nextImage(cox);
		}

		assertThat(pixels(view.nextImage(dying("Paprika", LadybugColor.BLUE, 400)))).isEqualTo(first);
		assertThat(pixels(view.nextImage(cox))).isNotEqualTo(first);

		view.forget("Cox");

		assertThat(pixels(view.nextImage(cox))).isEqualTo(first);
	}

	@Test
	@DisplayName("Agonie sans durée : l'image vide tout de suite")
	void dyingWithoutDurationIsEmpty() {
		var view = prepared(new LadybugDyingView(properties(false)));

		assertThat(pixels(view.nextImage(dying("Cox", LadybugColor.BLUE, 0))))
		        .isEqualTo(pixels(ImageUtils.rotateImage(GameImages.EMPTY.getImage(), 0)));
	}
}
