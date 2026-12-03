package com.kycox.game.constant.level;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Le rendu du niveau peut être imposé au lancement, pour tester chaque style. */
class LevelRenderingTest {
	@AfterEach
	void clearProperty() {
		System.clearProperty(LevelRendering.RENDERING_PROPERTY);
	}

	@Test
	void aValidPropertyForcesTheRendering() {
		for (var rendering : LevelRendering.values()) {
			System.setProperty(LevelRendering.RENDERING_PROPERTY, rendering.name());

			assertThat(LevelRendering.getRandomizeLevelRendering()).isEqualTo(rendering);
		}
	}

	@Test
	void anUnknownValueFallsBackToARandomRendering() {
		System.setProperty(LevelRendering.RENDERING_PROPERTY, "N_IMPORTE_QUOI");

		assertThat(LevelRendering.getRandomizeLevelRendering()).isIn((Object[]) LevelRendering.values());
	}

	@Test
	void withoutPropertyTheRenderingIsRandomButValid() {
		assertThat(LevelRendering.getRandomizeLevelRendering()).isIn((Object[]) LevelRendering.values());
	}
}
