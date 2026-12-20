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
package com.kycox.game.engine.view.screen;

/** Le clignotement d'un Ladybug protégé, au même rythme que sur le web. */
public final class ProtectionBlink {
	/** Battements passés dans chacun des deux états. */
	static final int BEATS_PER_STATE = 3;
	private int beats;

	public void beat() {
		beats++;
	}

	boolean isFaded() {
		return beats / BEATS_PER_STATE % 2 == 1;
	}
}
