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
package com.kycox.game.libgdx.scene;

import java.util.List;

import com.kycox.game.presentation.WallStroke;

/**
 * Tout ce qu'il y a à dessiner, calque par calque, du fond vers le devant.
 *
 * @param width    largeur du labyrinthe en pixels
 * @param height   hauteur du labyrinthe en pixels, bandeau non compris
 * @param floor    images posées au sol, sous les points : la gomme d'une case reste visible
 * @param labels   bandeau et messages
 */
public record Scene(int width, int height, List<WallStroke> walls, List<Picture> floor, List<DoorFace> doors,
        List<Dot> dots, List<Picture> pictures, List<Label> labels) {

	/** La hauteur à montrer, bandeau compris. */
	public int totalHeight() {
		return height + HudTexts.BANNER_HEIGHT;
	}
}
