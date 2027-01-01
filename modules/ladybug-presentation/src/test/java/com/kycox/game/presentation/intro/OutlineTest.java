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
package com.kycox.game.presentation.intro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OutlineTest {

	@Test
	@DisplayName("Lignes, horizontales, verticales et courbes s'enchaînent depuis le dernier point")
	void everyCommandStartsFromTheLastPoint() {
		var path = Outline.parse("M10 20 H30 V-5.5 L40 50 Q45 60 50 50 C50 40 60 40 60 50");

		assertThat(path.polylines()).hasSize(1);
		assertThat(path.polylines().getFirst().getLast()).isEqualTo(new LogoPoint(60, 50));
		assertThat(path.bounds().minY()).isEqualTo(-5.5);
	}

	@Test
	@DisplayName("Chaque contour reste à part, et se referme sur son départ")
	void eachContourClosesOnItsStart() {
		var ring = Outline.parse("M0 0 H30 V30 H0 Z M10 10 H20 V20 H10 Z");

		assertThat(ring.bounds()).isEqualTo(new LogoBounds(0, 0, 30, 30));
		assertThat(ring.polylines()).hasSize(2)
		        .allSatisfy(contour -> assertThat(contour.getLast()).isEqualTo(contour.getFirst()));
	}

	@Test
	@DisplayName("Une commande inconnue est refusée, en la nommant")
	void unknownCommandIsRefused() {
		assertThatIllegalArgumentException().isThrownBy(() -> Outline.parse("M0 0 A5 5 0 0 1 10 10"))
		        .withMessageContaining("A");
	}
}
