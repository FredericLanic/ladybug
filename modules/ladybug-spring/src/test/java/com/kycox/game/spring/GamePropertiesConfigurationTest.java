/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/**
 * Spring lit {@code ladybug.properties} et en fait le {@code GameProperties} du jeu.
 */
@Tag("integration")
class GamePropertiesConfigurationTest {

	@Test
	@DisplayName("les réglages du fichier ladybug.properties arrivent dans GameProperties")
	void theFileSettingsReachGameProperties() {
		try (var context = new AnnotationConfigApplicationContext(GamePropertiesConfiguration.class)) {
			var properties = context.getBean(com.kycox.game.properties.GameProperties.class);

			assertThat(properties.hasLadybugSkin()).isTrue();
			assertThat(properties.hasGhostHeadBand()).isFalse();
			assertThat(properties.hasGhostHat()).isTrue();
			assertThat(properties.hasSpritesVolume()).isTrue();
		}
	}
}
