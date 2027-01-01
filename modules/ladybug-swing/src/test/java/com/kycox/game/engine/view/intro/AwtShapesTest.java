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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.presentation.intro.Outline;

class AwtShapesTest {

	@Test
	@DisplayName("Un contour dans un autre fait un trou")
	void anInnerOutlineIsAHole() {
		var ring = AwtShapes.of(Outline.parse("M0 0 H30 V30 H0 Z M10 10 H20 V20 H10 Z"));

		assertThat(ring.contains(5, 5)).isTrue();
		assertThat(ring.contains(15, 15)).isFalse();
	}
}
