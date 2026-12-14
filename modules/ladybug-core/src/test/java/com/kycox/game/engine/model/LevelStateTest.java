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
package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.LevelRendering;

/**
 * Tests de {@link LevelState}, l'état du niveau décidé par le jeu (étape 4.5).
 */
class LevelStateTest {
	private final LevelState levelState = new LevelState();

	@AfterEach
	void clearLitLampProperty() {
		System.clearProperty(LevelState.LIT_LAMP_PROPERTY);
	}

	@Test
	@DisplayName("la propriété ladybug.litLamp impose la lampe allumée ou éteinte à chaque niveau")
	void litLampPropertyForcesTheLampMode() {
		System.setProperty(LevelState.LIT_LAMP_PROPERTY, "true");
		levelState.drawLitLampMode(1);
		assertThat(levelState.isLitLampMode()).isTrue();

		System.setProperty(LevelState.LIT_LAMP_PROPERTY, "false");
		levelState.drawLitLampMode(50);
		assertThat(levelState.isLitLampMode()).isFalse();
	}

	@Test
	@DisplayName("sur l'écran de présentation, les murs ont le style par défaut")
	void presentationUsesTheDefaultRendering() {
		levelState.drawLevelRendering(false);
		assertThat(levelState.getLevelRendering()).isEqualTo(LevelRendering.getDefaultLevelRendering());
	}

	@Test
	@DisplayName("pendant une partie, le style des murs est l'un des styles connus")
	void inGameUsesAKnownRendering() {
		levelState.drawLevelRendering(true);
		assertThat(levelState.getLevelRendering()).isIn((Object[]) LevelRendering.values());
	}

	@Test
	@DisplayName("F6 allume puis éteint la lampe")
	void toggleLitLampMode() {
		var before = levelState.isLitLampMode();
		levelState.toggleLitLampMode();
		assertThat(levelState.isLitLampMode()).isNotEqualTo(before);
		levelState.toggleLitLampMode();
		assertThat(levelState.isLitLampMode()).isEqualTo(before);
	}

	@Test
	void aChosenLampStaysLitAtEveryLevel() {
		System.setProperty(LevelState.LIT_LAMP_PROPERTY, "false");
		levelState.chooseLampRule(LampRule.ALWAYS);

		levelState.drawLitLampMode(1);

		assertThat(levelState.isLitLampMode()).isTrue();
		assertThat(levelState.lastLevel()).isPositive();
	}

	@Test
	void anUncheckedLampNeverLights() {
		System.setProperty(LevelState.LIT_LAMP_PROPERTY, "true");
		levelState.chooseLampRule(LampRule.NEVER);

		levelState.drawLitLampMode(30);

		assertThat(levelState.isLitLampMode()).isFalse();
	}

	@Test
	void theSoloLampStaysOutBeforeLevelFour() {
		System.setProperty(LevelState.LIT_LAMP_PROPERTY, "true");
		levelState.chooseLampRule(LampRule.DRAWN_FROM_LEVEL_4);

		levelState.drawLitLampMode(3);
		assertThat(levelState.isLitLampMode()).isFalse();

		levelState.drawLitLampMode(4);
		assertThat(levelState.isLitLampMode()).isTrue();
	}
}
