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
package com.kycox.game.libgdx;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.presentation.WallStroke;

class WallsCacheTest {
	private static final List<WallStroke> WALLS = List.of(new WallStroke.Line(0, 0, 48, 0));

	private final WallsCache cache = new WallsCache();
	private final AtomicInteger redraws = new AtomicInteger();

	private int refresh(List<WallStroke> walls, int pixelWidth) {
		cache.refresh(walls, pixelWidth, redraws::incrementAndGet);
		return redraws.get();
	}

	@Test
	@DisplayName("des murs inchangés ne sont dessinés qu'une fois")
	void unchangedWallsAreDrawnOnce() {
		refresh(WALLS, 720);

		assertThat(refresh(WALLS, 720)).isEqualTo(1);
	}

	@Test
	@DisplayName("d'autres murs ou une autre taille à l'écran les font redessiner")
	void newWallsOrSizeAreDrawnAgain() {
		refresh(WALLS, 720);

		assertThat(refresh(List.of(), 720)).isEqualTo(2);
		assertThat(refresh(List.of(), 1080)).isEqualTo(3);
	}

	@Test
	@DisplayName("une image peut-être perdue est refaite")
	void aLostImageIsDrawnAgain() {
		refresh(WALLS, 720);

		cache.invalidate();

		assertThat(refresh(WALLS, 720)).isEqualTo(2);
	}
}
