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

import com.kycox.game.tools.GameMainConstants;

/**
 * Échelle de difficulté (idée I24) : numéro du niveau à partir duquel la
 * difficulté ne monte plus (vitesses, lampe, sensibilité des fantômes). Réglée
 * dans le XML (`maxDifficultyLevel`) ; elle remplace la constante
 * {@code NBR_LEVELS} qui était recopiée dans quatre classes.
 * <p>
 * Elle porte aussi le dernier niveau de la partie (`lastLevel`, I24 partie A) :
 * le réussir gagne la partie. Il ne peut pas être plus petit que le plafond de
 * difficulté.
 *
 * @param maxDifficultyLevel dernier niveau où la difficulté augmente (au moins 2)
 * @param lastLevel          dernier niveau de la partie (au moins {@code maxDifficultyLevel})
 */
public record DifficultyScale(int maxDifficultyLevel, int lastLevel) {
	/** Valeur historique : 30 niveaux, sans dernier niveau. */
	public static final DifficultyScale DEFAULT = new DifficultyScale(GameMainConstants.NBR_LEVELS);

	/**
	 * Échelle sans dernier niveau : la partie continue jusqu'à la défaite.
	 *
	 * @param maxDifficultyLevel dernier niveau où la difficulté augmente (au moins 2)
	 */
	public DifficultyScale(int maxDifficultyLevel) {
		this(maxDifficultyLevel, Integer.MAX_VALUE);
	}

	/** Niveau pris en compte par les courbes : la difficulté ne monte plus au-delà du plafond. */
	public int capped(int numLevel) {
		return Math.min(numLevel, maxDifficultyLevel);
	}

	/** Vrai quand ce niveau est le dernier de la partie (ou au-delà) : le réussir gagne la partie. */
	public boolean isLastLevel(int numLevel) {
		return numLevel >= lastLevel;
	}

	public DifficultyScale {
		if (maxDifficultyLevel < 2) {
			throw new IllegalArgumentException("maxDifficultyLevel doit valoir au moins 2 : " + maxDifficultyLevel);
		}
		if (lastLevel < maxDifficultyLevel) {
			throw new IllegalArgumentException("lastLevel (" + lastLevel
			        + ") ne peut pas être plus petit que maxDifficultyLevel (" + maxDifficultyLevel + ")");
		}
	}
}
