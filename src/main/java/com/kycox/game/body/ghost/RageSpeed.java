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

import com.kycox.game.tools.maths.BlinkySpeedIndex;
import com.kycox.game.tools.maths.SpeedFunction;

/**
 * Décorateur de {@link StandardSpeed} : ajoute la rage de Blinky. Quand le
 * fantôme est à l'ordinateur et pas effrayé, il accélère selon le pourcentage de
 * gommes mangées ; sinon la vitesse est celle du décoré.
 */
public final class RageSpeed implements GhostSpeedPolicy {
	private final GhostSpeedPolicy decorated;
	private final BlinkySpeedIndex rage;

	public RageSpeed(GhostSpeedPolicy decorated, BlinkySpeedIndex rage) {
		this.decorated = decorated;
		this.rage = rage;
	}

	@Override
	public int startIndex(SpeedFunction speedFunction, int numLevel) {
		return decorated.startIndex(speedFunction, numLevel);
	}

	@Override
	public int currentIndex(int startIndex, boolean scared, boolean computed, int perCent) {
		var standard = decorated.currentIndex(startIndex, scared, computed, perCent);
		if (scared || !computed) {
			return standard;
		}
		return standard + rage.getIncrementSpeedIndex(perCent);
	}

	@Override
	public void setNumLevel(int numLevel) {
		decorated.setNumLevel(numLevel);
		rage.setNumLevel();
	}
}
