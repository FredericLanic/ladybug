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
package com.kycox.game.body.ghost;

import com.kycox.game.tools.maths.SpeedFunction;

/**
 * Vitesse standard : celle du niveau (mode {@link Mode#NORMAL}) ou un cran en
 * dessous ({@link Mode#MINUS}) au départ, et un cran de moins quand le fantôme
 * est effrayé. Le mode se règle dans le XML.
 */
public final class StandardSpeed implements GhostSpeedPolicy {

	/** Vitesse de départ par rapport à la base du niveau. */
	public enum Mode {
		NORMAL, MINUS
	}

	private final Mode mode;

	public StandardSpeed(Mode mode) {
		this.mode = mode;
	}

	@Override
	public int startIndex(SpeedFunction speedFunction, int numLevel) {
		return mode == Mode.MINUS ? speedFunction.getRealIndexSpeedMinus(numLevel) : speedFunction.getRealIndexSpeed(numLevel);
	}

	@Override
	public int currentIndex(int numLevel, int startIndex, boolean scared, boolean computed, int perCent) {
		return scared ? startIndex - 1 : startIndex;
	}
}
