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

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

final class Directions {
	private Directions() {
	}

	/** La direction d'un écart : en diagonale, l'axe le plus poussé l'emporte, comme à la manette. */
	static Position of(float dx, float dy) {
		if (Math.abs(dx) > Math.abs(dy)) {
			return dx > 0 ? GameMainConstants.POINT_RIGHT : GameMainConstants.POINT_LEFT;
		}
		return dy > 0 ? GameMainConstants.POINT_DOWN : GameMainConstants.POINT_UP;
	}
}
