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
package com.kycox.game.engine.view.intro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SvgPathTest {

	@Test
	@DisplayName("Lignes, horizontales, verticales et courbes s'enchaînent depuis le dernier point")
	void everyCommandStartsFromTheLastPoint() {
		var path = SvgPath.parse("M10 20 H30 V-5.5 L40 50 Q45 60 50 50 C50 40 60 40 60 50");

		assertThat(path.getCurrentPoint()).isEqualTo(new Point2D.Double(60, 50));
		assertThat(path.getBounds2D().getMinY()).isEqualTo(-5.5);
	}

	@Test
	@DisplayName("Un contour dans un autre fait un trou")
	void anInnerOutlineIsAHole() {
		var ring = SvgPath.parse("M0 0 H30 V30 H0 Z M10 10 H20 V20 H10 Z");

		assertThat(ring.getBounds2D()).isEqualTo(new Rectangle2D.Double(0, 0, 30, 30));
		assertThat(ring.contains(5, 5)).isTrue();
		assertThat(ring.contains(15, 15)).isFalse();
	}

	@Test
	@DisplayName("Une commande inconnue est refusée, en la nommant")
	void unknownCommandIsRefused() {
		assertThatIllegalArgumentException().isThrownBy(() -> SvgPath.parse("M0 0 A5 5 0 0 1 10 10"))
		        .withMessageContaining("A");
	}
}
