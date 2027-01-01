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
import static org.assertj.core.api.Assertions.within;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MeasuredPathTest {
	private final MeasuredPath corner = new MeasuredPath(Outline.parse("M0 0 H10 V20"));

	@Test
	@DisplayName("La longueur est celle de tous les segments")
	void lengthAddsUpTheSegments() {
		assertThat(corner.length()).isEqualTo(30);
	}

	@Test
	@DisplayName("Une courbe est mesurée le long de la courbe")
	void aCurveIsMeasuredAlongTheCurve() {
		// quart de cercle de rayon 100
		var quarter = new MeasuredPath(Outline.parse("M100 0 C100 55.23 55.23 100 0 100"));

		assertThat(quarter.length()).isCloseTo(Math.PI * 50, within(0.5));
	}

	@Test
	@DisplayName("On avance sur le premier segment, puis après le coin")
	void pointsFollowThePath() {
		assertThat(corner.pointAt(4)).isEqualTo(new LogoPoint(4, 0));
		assertThat(corner.pointAt(15)).isEqualTo(new LogoPoint(10, 5));
	}

	@Test
	@DisplayName("Hors du chemin, on reste à son bout")
	void outsideThePathIsItsEnd() {
		assertThat(corner.pointAt(-3)).isEqualTo(new LogoPoint(0, 0));
		assertThat(corner.pointAt(99)).isEqualTo(new LogoPoint(10, 20));
	}

	@Test
	@DisplayName("Le début du chemin s'arrête à la longueur demandée")
	void theBeginningStopsAtTheLength() {
		assertThat(corner.beginning(0)).containsExactly(new LogoPoint(0, 0));
		assertThat(corner.beginning(15)).containsExactly(new LogoPoint(0, 0), new LogoPoint(10, 0),
		        new LogoPoint(10, 5));
		assertThat(corner.beginning(99)).hasSize(3);
	}

	@Test
	@DisplayName("La distance au plus près d'un point voisin")
	void nearestDistance() {
		assertThat(corner.distanceNearestTo(new LogoPoint(-1, 0))).isZero();
		assertThat(corner.distanceNearestTo(new LogoPoint(12, 0))).isEqualTo(10);
		assertThat(corner.distanceNearestTo(new LogoPoint(10, 30))).isEqualTo(30);
	}
}
