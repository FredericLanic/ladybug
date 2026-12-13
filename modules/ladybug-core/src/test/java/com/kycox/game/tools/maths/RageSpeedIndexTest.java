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
package com.kycox.game.tools.maths;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests de {@link RageSpeedIndex} : bonus de vitesse de Krok selon le
 * pourcentage de gommes mangées. La parabole passe par (0, 0), (80, 1) et
 * (100, 3).
 */
class RageSpeedIndexTest {
	private RageSpeedIndex rageSpeedIndex;

	@BeforeEach
	void setUp() {
		rageSpeedIndex = new RageSpeedIndex();
	}

	@ParameterizedTest(name = "niveau {0} -> rage à fond dès {1} % mangé")
	@CsvSource({ "1, 100", "16, 82", "30, 65" })
	@DisplayName("La rage arrive plus tôt avec le niveau : seuil de 100 % (niveau 1) à 65 % (niveau 30)")
	void rageArrivesEarlierWithTheLevel(int numLevel, int thresholdPerCent) {
		assertThat(rageSpeedIndex.getIncrementSpeedIndex(numLevel, thresholdPerCent)).isEqualTo(3);
		assertThat(rageSpeedIndex.getIncrementSpeedIndex(numLevel, thresholdPerCent - 10)).isLessThan(3);
	}

	@Test
	@DisplayName("Au-delà du seuil, plateau : la rage ne monte plus")
	void plateauAboveTheThreshold() {
		assertThat(rageSpeedIndex.getIncrementSpeedIndex(30, 100)).isEqualTo(3);
	}

	@Test
	@DisplayName("Au-delà du plafond de difficulté, le seuil ne baisse plus")
	void thresholdStopsFallingAboveTheCeiling() {
		assertThat(rageSpeedIndex.getIncrementSpeedIndex(60, 70)).isEqualTo(rageSpeedIndex.getIncrementSpeedIndex(30, 70));
	}

	@ParameterizedTest(name = "{0} % mangé -> +{1}")
	@CsvSource({ "0, 0", "50, 0", "79, 0", "80, 1", "81, 1", "99, 2", "100, 3" })
	@DisplayName("Krok accélère à la fin du labyrinthe : +1 à 80 %, +3 à 100 %")
	void bonusFollowsTheCurve(int perCent, int expectedBonus) {
		assertThat(rageSpeedIndex.getIncrementSpeedIndex(1, perCent)).isEqualTo(expectedBonus);
	}
}
