package com.kycox.game.properties;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Propriété {@code sprites.volume} : 1 = personnages en volume, 0 = images plates.
 */
class GamePropertiesVolumeTest {

	private static GameProperties withVolume(String value) {
		var properties = new GameProperties();
		ReflectionTestUtils.setField(properties, "spritesVolume", value);
		return properties;
	}

	@Test
	@DisplayName("1 allume le volume")
	void oneTurnsVolumeOn() {
		assertThat(withVolume("1").hasSpritesVolume()).isTrue();
	}

	@Test
	@DisplayName("0 éteint le volume")
	void zeroTurnsVolumeOff() {
		assertThat(withVolume("0").hasSpritesVolume()).isFalse();
	}
}
