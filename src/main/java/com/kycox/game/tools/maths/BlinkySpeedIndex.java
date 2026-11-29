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

import lombok.Setter;

/**
 * Bonus de vitesse de la rage de Blinky, selon le pourcentage de gommes mangées.
 * <p>
 * Parabole aX²+bX (c=0) qui passe par (0, 0), (R, 1) et (100, 3), avec R = 80.
 * La rage arrive de plus en plus tôt avec le niveau : le pourcentage est ramené
 * au seuil {@code T} du niveau, qui va de 100 % (niveau 1) à {@code Tmin} au
 * dernier niveau de l'échelle de difficulté ; au-delà de T, c'est un plateau.
 */
public class BlinkySpeedIndex {
	private static final double CENT_PER_CENT = 100.0;
	private static final double LEVEL_PER_CENT = 80.0;
	private static final double A = (CENT_PER_CENT - 3 * LEVEL_PER_CENT)
	        / (LEVEL_PER_CENT * LEVEL_PER_CENT * CENT_PER_CENT - LEVEL_PER_CENT * CENT_PER_CENT * CENT_PER_CENT);
	private static final double B = (CENT_PER_CENT * CENT_PER_CENT - 3 * LEVEL_PER_CENT * LEVEL_PER_CENT)
	        / (LEVEL_PER_CENT * CENT_PER_CENT * (CENT_PER_CENT - LEVEL_PER_CENT));

	/** Tmin : seuil de la rage au dernier niveau, en % de gommes mangées (XML). */
	@Setter
	private double minimumThreshold = 65.0;
	@Setter
	private DifficultyScale difficultyScale = DifficultyScale.DEFAULT;

	/**
	 * Bonus de rage. Le niveau est passé à chaque appel plutôt que mémorisé : le
	 * jeu ne prévient pas les fantômes d'un changement de niveau.
	 */
	public int getIncrementSpeedIndex(int numLevel, int perCent) {
		var x = Math.min(CENT_PER_CENT, perCent * CENT_PER_CENT / threshold(numLevel));
		return (int) (A * x * x + B * x);
	}

	/** T du niveau : de 100 % au niveau 1 à Tmin au dernier niveau de l'échelle. */
	private double threshold(int numLevel) {
		var level = difficultyScale.capped(numLevel);
		return CENT_PER_CENT
		        - (level - 1) * (CENT_PER_CENT - minimumThreshold) / (difficultyScale.maxDifficultyLevel() - 1);
	}
}
