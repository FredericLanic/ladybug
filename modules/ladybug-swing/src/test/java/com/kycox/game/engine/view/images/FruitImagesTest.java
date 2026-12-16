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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.properties.GameProperties;

/**
 * Les images des fruits côté vue : éclairées et gardées en mémoire avec sprites.volume, plates
 * sinon, et un fruit par numéro de {@code Fruits}.
 */
class FruitImagesTest {

	private static FruitImages fruitImages(boolean volume) {
		var properties = mock(GameProperties.class);
		when(properties.hasSpritesVolume()).thenReturn(volume);
		return new FruitImages(properties);
	}

	@Test
	@DisplayName("avec le volume, l'image du fruit est éclairée et gardée en mémoire")
	void litImageIsComputedOnce() {
		var images = fruitImages(true);

		var first = images.imageOf(5);

		assertThat(first).isNotSameAs(FruitsImages.APPLE.getImage());
		assertThat(images.imageOf(5)).isSameAs(first);
		assertThat(images.isSwaying()).isTrue();
	}

	@Test
	@DisplayName("sans le volume (sprites.volume = 0), le fruit garde son image plate")
	void flatWhenVolumeIsOff() {
		var images = fruitImages(false);

		assertThat(images.imageOf(5)).isSameAs(FruitsImages.APPLE.getImage());
		assertThat(images.isSwaying()).isFalse();
	}

	@Test
	@DisplayName("sans propriétés (tests), le fruit garde son image plate")
	void flatWithoutProperties() {
		assertThat(new FruitImages(null).imageOf(5)).isSameAs(FruitsImages.APPLE.getImage());
	}

	@Test
	@DisplayName("chaque numéro de fruit a son image, et un numéro inconnu donne la cerise")
	void eachFruitHasItsImage() {
		assertThat(FruitImages.flatImageOf(1)).isEqualTo(FruitsImages.CHERRY);
		assertThat(FruitImages.flatImageOf(2)).isEqualTo(FruitsImages.PRETZEL);
		assertThat(FruitImages.flatImageOf(3)).isEqualTo(FruitsImages.ORANGE);
		assertThat(FruitImages.flatImageOf(4)).isEqualTo(FruitsImages.STRAWBERRY);
		assertThat(FruitImages.flatImageOf(5)).isEqualTo(FruitsImages.APPLE);
		assertThat(FruitImages.flatImageOf(6)).isEqualTo(FruitsImages.PEAR);
		assertThat(FruitImages.flatImageOf(7)).isEqualTo(FruitsImages.BANANA);
		assertThat(FruitImages.flatImageOf(0)).isEqualTo(FruitsImages.CHERRY);
		assertThat(FruitImages.flatImageOf(99)).isEqualTo(FruitsImages.CHERRY);
	}
}
