package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * Spring lit {@code ladybug.properties} et en fait le {@code GameProperties} du jeu.
 */
class GamePropertiesConfigurationTest {

	@Test
	@DisplayName("les réglages du fichier ladybug.properties arrivent dans GameProperties")
	void theFileSettingsReachGameProperties() {
		try (var context = new AnnotationConfigApplicationContext(GamePropertiesConfiguration.class)) {
			var properties = context.getBean(com.kycox.game.properties.GameProperties.class);

			assertThat(properties.getLadybugColor()).isEqualTo("blue");
			assertThat(properties.hasLadybugSkin()).isTrue();
			assertThat(properties.hasGhostHeadBand()).isFalse();
			assertThat(properties.hasGhostHat()).isTrue();
			assertThat(properties.hasSpritesVolume()).isTrue();
		}
	}
}
