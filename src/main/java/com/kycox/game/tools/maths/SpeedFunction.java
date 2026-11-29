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
package com.kycox.game.tools.maths;

import com.kycox.game.constant.game.GameMainConstants;

import lombok.Setter;

public class SpeedFunction {
	private double a = 0;
	private double b = 0;
	private final double highLimit = GameMainConstants.VALID_SPEEDS.size();
	@Setter
	private double lowLimit;
	@Setter
	private DifficultyScale difficultyScale = DifficultyScale.DEFAULT;

	public int getRealIndexSpeed(int numLevel) {
		// calcul de l'index de la vitesse
		// plafonné : au-delà du dernier niveau de l'échelle, la vitesse ne monte plus, et
		// l'indice reste dans la liste des vitesses (avant, il pouvait la dépasser)
		var id = (int) (a * difficultyScale.capped(numLevel) + b);
		return Math.min(id, GameMainConstants.VALID_SPEEDS.size() - 1);
	}

	public int getRealIndexSpeedMinus(int numLevel) {
		// calcul de l'index de la vitesse
		var id = getRealIndexSpeed(numLevel);
		if (id > 0) {
			id--;
		}
		return id;
	}

	public int getRealIndexSpeedPlus(int numLevel) {
		// calcul de l'index de la vitesse
		var id = getRealIndexSpeed(numLevel);
		if (id < highLimit - 1) {
			id++;
		}
		return id;
	}

	public void init() {
		a = (highLimit - lowLimit) / (difficultyScale.maxDifficultyLevel() - 1);
		b = lowLimit - a;
	}
}
