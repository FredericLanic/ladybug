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
 * Façon dont un fantôme règle sa vitesse (étape 6.2). Une politique ne fait que
 * des calculs d'indices de vitesse ; {@link Ghost} décide quand les appliquer.
 */
public interface GhostSpeedPolicy {

	/** Indice de vitesse au début du niveau. */
	int startIndex(SpeedFunction speedFunction, int numLevel);

	/**
	 * Indice de vitesse à utiliser maintenant.
	 *
	 * @param startIndex indice de départ du niveau
	 * @param scared     le fantôme est effrayé
	 * @param computed   le fantôme est joué par l'ordinateur
	 * @param perCent    pourcentage de gommes déjà mangées
	 */
	int currentIndex(int startIndex, boolean scared, boolean computed, int perCent);

	/** Prévient la politique d'un nouveau niveau (inutile pour la plupart). */
	default void setNumLevel(int numLevel) {
		// rien par défaut
	}
}
