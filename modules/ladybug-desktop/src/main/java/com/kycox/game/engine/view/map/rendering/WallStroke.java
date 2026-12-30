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
package com.kycox.game.engine.view.map.rendering;

/**
 * Un trait de mur à dessiner, en pixels du labyrinthe, sans bibliothèque de dessin.
 *
 * <p>Les angles des arcs sont en degrés, dans le sens contraire des aiguilles d'une montre
 * à partir de l'est (la convention d'AWT).</p>
 */
public sealed interface WallStroke {

	/** Un segment droit, d'un point à l'autre. */
	record Line(int x1, int y1, int x2, int y2) implements WallStroke {
	}

	/**
	 * Un quart de cercle inscrit dans le carré de coin haut-gauche (x, y).
	 *
	 * @param sweepAngle angle parcouru depuis {@code startAngle} ; négatif : dans l'autre sens
	 */
	record Arc(int x, int y, int diameter, int startAngle, int sweepAngle) implements WallStroke {
	}
}
