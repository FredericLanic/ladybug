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

/** Un point du dessin du logo. */
public record LogoPoint(double x, double y) {
	double distanceTo(LogoPoint other) {
		return Math.hypot(other.x - x, other.y - y);
	}

	LogoPoint towards(LogoPoint other, double share) {
		return new LogoPoint(x + (other.x - x) * share, y + (other.y - y) * share);
	}
}
