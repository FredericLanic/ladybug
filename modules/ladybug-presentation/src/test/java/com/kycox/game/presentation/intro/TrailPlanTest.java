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
package com.kycox.game.presentation.intro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TrailPlanTest {

	@Test
	@DisplayName("Rien à bleuir avant que Ladybug entre dans le logo ; ensuite, la nuance la plus pâle d'abord")
	void theTrailStartsPale() {
		assertThat(TrailPlan.at(0)).isEmpty();
		assertThat(TrailPlan.at(20)).extracting(TrailPlan.Stroke::color).containsExactly(0xDBE7FF);
	}

	@Test
	@DisplayName("Bien après, tous les chemins sont dans la nuance la plus foncée, les autres sont inutiles")
	void onlyTheDarkestShadeRemains() {
		assertThat(TrailPlan.at(100_000)).hasSize(5).extracting(TrailPlan.Stroke::color).containsOnly(0x3D7EFF);
	}
}
