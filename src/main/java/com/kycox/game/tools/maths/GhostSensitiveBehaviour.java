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

import com.kycox.game.tools.Utils;
import lombok.Setter;

/**
 * Probabilité de comportement
 * Fonction y = ax + b où x est le niveau
 * Qui résoud : (1, lowLimit); (maxDifficultyLevel, highLimit)
 * Retourne vrai si le nombre aléatoire (0-100) est en dessous de y
 * <p>
 * Bornes réglables dans le XML (dette D30, 29/11/2026) : de 20 % au niveau 1 à
 * 70 % au dernier niveau de l'échelle de difficulté.
 */
public class GhostSensitiveBehaviour {
	private static final int SCALE = 100;
	private double y = 0;
	/** Probabilité (en %) au niveau 1. */
	@Setter
	private double lowLimit = 20;
	/** Probabilité (en %) au dernier niveau de l'échelle de difficulté. */
	@Setter
	private double highLimit = 70;
	@Setter
	private DifficultyScale difficultyScale = DifficultyScale.DEFAULT;

	public boolean isActive() {
		return (Utils.generateRandomInt(SCALE) + 1) < y;
	}

	public void setNumLevel(int numLevel) {
		double a;
		double b;
		a = (highLimit - lowLimit) / (difficultyScale.maxDifficultyLevel() - 1);
		b = lowLimit - a;
		y = (a * difficultyScale.capped(numLevel) + b);
	}
}
