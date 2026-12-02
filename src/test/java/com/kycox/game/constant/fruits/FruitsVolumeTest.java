package com.kycox.game.constant.fruits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.kycox.game.properties.GameProperties;

/** Volume des fruits : éclairés et gardés en mémoire, ou images plates si sprites.volume = 0. */
class FruitsVolumeTest {

	private static Fruits fruits(boolean volume) {
		var properties = mock(GameProperties.class);
		when(properties.hasSpritesVolume()).thenReturn(volume);
		var fruits = new Fruits();
		ReflectionTestUtils.setField(fruits, "gameProperties", properties);
		return fruits;
	}

	@Test
	@DisplayName("avec le volume, l'image du fruit est éclairée et gardée en mémoire")
	void litImageIsComputedOnce() {
		var fruits = fruits(true);

		var first = fruits.getFruitImgById(5);

		assertThat(first).isNotSameAs(FruitsImages.APPLE.getImage());
		assertThat(fruits.getFruitImgById(5)).isSameAs(first);
	}

	@Test
	@DisplayName("sans le volume (sprites.volume = 0), le fruit garde son image plate")
	void flatWhenVolumeIsOff() {
		assertThat(fruits(false).getFruitImgById(5)).isSameAs(FruitsImages.APPLE.getImage());
	}

	@Test
	@DisplayName("sans propriétés (tests), le fruit garde son image plate")
	void flatWithoutProperties() {
		assertThat(new Fruits().getFruitImgById(5)).isSameAs(FruitsImages.APPLE.getImage());
	}
}
