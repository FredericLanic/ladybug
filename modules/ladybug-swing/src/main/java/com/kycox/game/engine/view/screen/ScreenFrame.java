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
package com.kycox.game.engine.view.screen;

import java.awt.image.ImageObserver;

import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;

/**
 * Ce qu'un écran reçoit pour se dessiner : la photo du battement, et le
 * composant qui suit le chargement des images.
 */
public record ScreenFrame(GameSnapshot snapshot, ImageObserver observer) {
	/** Largeur du labyrinthe en pixels (étape 4.4 : calculée par la vue). */
	public int width() {
		return snapshot.maze().nbrBlocksByLine() * GameMainConstants.BLOCK_SIZE;
	}

	/** Hauteur du labyrinthe en pixels. */
	public int height() {
		return snapshot.maze().nbrLines() * GameMainConstants.BLOCK_SIZE;
	}

	/** Ordonnée du milieu du labyrinthe. */
	public int middleY() {
		return height() / 2;
	}
}
