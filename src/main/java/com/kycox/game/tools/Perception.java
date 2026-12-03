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
package com.kycox.game.tools;

/**
 * Ce que perçoit un personnage (fantôme ou Ladybug), en cases (étape 6.3).
 *
 * @param lightRadius        rayon du labyrinthe éclairé autour du personnage
 * @param detectRadius       rayon dans lequel il voit les fantômes
 * @param seesOpponentAlways vrai s'il voit son adversaire même dans le noir
 *                           (pas encore utilisé : fixé à {@code false})
 * @param hiddenZoneRadius   rayon vu autour du personnage quand il est dans une zone cachée
 */
public record Perception(double lightRadius, double detectRadius, boolean seesOpponentAlways,
        double hiddenZoneRadius) {
	/** Dans une zone cachée, on voit une case autour de soi. */
	public static final double DEFAULT_HIDDEN_ZONE_RADIUS = 1.0;

	public Perception(double lightRadius, double detectRadius, boolean seesOpponentAlways) {
		this(lightRadius, detectRadius, seesOpponentAlways, DEFAULT_HIDDEN_ZONE_RADIUS);
	}

	/** Valeurs de toujours : labyrinthe éclairé à 3,5 cases, fantômes vus à 4 cases. */
	public static final Perception STANDARD = new Perception(3.5, 4.0, false);
}
