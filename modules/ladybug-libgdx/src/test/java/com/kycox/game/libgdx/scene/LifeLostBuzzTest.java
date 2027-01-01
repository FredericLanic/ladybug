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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

class LifeLostBuzzTest {
	private static final List<Sounds> DYING = List.of(Sounds.LADYBUG_IS_DYING);

	private final Vibration vibration = mock(Vibration.class);
	private final LifeLostBuzz lifeLost = new LifeLostBuzz();

	@Test
	@DisplayName("une seule vibration par vie perdue, même si la mort est demandée plusieurs battements")
	void oneBuzzPerLostLife() {
		lifeLost.vibrateWith(vibration);

		lifeLost.receive(DYING);
		lifeLost.receive(DYING);
		lifeLost.receive(List.of(Sounds.LADYBUG_CHOMP));
		verify(vibration, times(1)).buzz();

		lifeLost.receive(DYING);
		verify(vibration, times(2)).buzz();
	}
}
