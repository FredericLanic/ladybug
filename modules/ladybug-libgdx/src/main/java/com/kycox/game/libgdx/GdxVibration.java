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

import com.badlogic.gdx.Input;
import com.kycox.game.libgdx.scene.Vibration;

/** La vibration vue par libGDX ; sur PC, elle ne fait rien. */
final class GdxVibration implements Vibration {
	static final int BUZZ_MILLISECONDS = 200;

	private final Input input;

	GdxVibration(Input input) {
		this.input = input;
	}

	@Override
	public void buzz() {
		input.vibrate(BUZZ_MILLISECONDS);
	}
}
