/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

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

import com.kycox.game.presentation.MazeOutline;

import java.awt.Graphics2D;

/**
 * Un style de dessin des murs du labyrinthe (traits fins, tuiles, etc.). Le
 * style à utiliser est choisi par le niveau ({@code LevelRendering}) et trouvé
 * par {@link DisplayRendering}.
 */
public interface Rendering {
	/**
	 * Dessine les murs d'une case.
	 *
	 * @param g2d     surface de dessin
	 * @param outline contour du labyrinthe
	 * @param x       abscisse du coin haut-gauche de la case, en pixels
	 * @param y       ordonnée du coin haut-gauche de la case, en pixels
	 */
	void displayScreenBlockBorders(Graphics2D g2d, MazeOutline outline, int x, int y);
}
