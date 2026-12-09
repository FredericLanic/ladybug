package com.kycox.game.engine.view.sound;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

/**
 * Durées des sons lues dans les fichiers, sans carte son (étape 3.5.3b).
 */
class WavSoundDurationsTest {
	private final WavSoundDurations soundDurations = new WavSoundDurations();

	@Test
	void levelStartMusicLastsFourSeconds() {
		assertThat(soundDurations.of(Sounds.GAME_BEGIN_LEVEL)).isEqualTo(4216);
	}

	@Test
	void everySoundHasADuration() {
		for (var sound : Sounds.values()) {
			assertThat(soundDurations.of(sound)).as(sound.name()).isPositive();
		}
	}

	@Test
	void unreadableSoundLastsZero() {
		var withoutFiles = new WavSoundDurations(sound -> null);
		assertThat(withoutFiles.of(Sounds.GAME_BEGIN_LEVEL)).isZero();
	}
}
