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

/**
 * Échelle de difficulté (idée I24) : numéro du niveau à partir duquel la
 * difficulté ne monte plus (vitesses, lampe, sensibilité des fantômes). Réglée
 * dans le XML (`maxDifficultyLevel`) ; elle remplace la constante
 * {@code NBR_LEVELS} qui était recopiée dans quatre classes.
 *
 * @param maxDifficultyLevel dernier niveau où la difficulté augmente (au moins 2)
 */
public record DifficultyScale(int maxDifficultyLevel) {
	/** Valeur historique : 30 niveaux. */
	public static final DifficultyScale DEFAULT = new DifficultyScale(GameMainConstants.NBR_LEVELS);

	/** Niveau pris en compte par les courbes : la difficulté ne monte plus au-delà du plafond. */
	public int capped(int numLevel) {
		return Math.min(numLevel, maxDifficultyLevel);
	}

	public DifficultyScale {
		if (maxDifficultyLevel < 2) {
			throw new IllegalArgumentException("maxDifficultyLevel doit valoir au moins 2 : " + maxDifficultyLevel);
		}
	}
}
