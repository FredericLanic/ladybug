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
package com.kycox.game.libgdx.scene;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScreenTest {
	private static final int WORLD_WIDTH = 720;
	private static final int WORLD_HEIGHT = 768;

	@Test
	@DisplayName("sur le téléphone, le jeu prend toute la largeur, sous l'encoche, et la vue descend jusqu'en bas")
	void theGameSitsUnderTheNotch() {
		var area = new Screen(720, 1600, 43).fit(WORLD_WIDTH, WORLD_HEIGHT);

		assertThat(area).isEqualTo(new ScreenArea(0, 0, 720, 1600 - 43, 1600 - 43));
	}

	@Test
	@DisplayName("dans une fenêtre aux proportions du jeu et sans encoche, il remplit tout")
	void theDefaultWindowIsFilled() {
		assertThat(new Screen(720, 768, 0).fit(WORLD_WIDTH, WORLD_HEIGHT)).isEqualTo(new ScreenArea(0, 0, 720, 768, 768));
	}

	@Test
	@DisplayName("dans une fenêtre large, il est réduit à la hauteur et centré en largeur")
	void aWideWindowCentresTheGame() {
		assertThat(new Screen(1000, 384, 0).fit(WORLD_WIDTH, WORLD_HEIGHT))
		        .isEqualTo(new ScreenArea(320, 0, 360, 384, 768));
	}
}
