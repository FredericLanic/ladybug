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
package com.kycox.game.libgdx;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

/** Un pinceau libGDX : on l'ouvre pour une image, on dessine, on le referme. */
interface Canvas extends Brush, Disposable {
	void begin(Matrix4 projection);

	void end();

	/**
	 * Refait l'image de fond, gardée en mémoire. À appeler hors de {@link #begin} et {@link #end}.
	 *
	 * @param width      largeur dessinée, dans les unités du jeu
	 * @param height     hauteur dessinée, dans les unités du jeu
	 * @param pixelWidth largeur de l'image, en pixels de l'écran
	 * @param painting   dessine le fond avec ce pinceau
	 */
	void recordBackground(float width, float height, int pixelWidth, Runnable painting);

	/** Recopie l'image de fond depuis le coin haut gauche, entre {@link #begin} et {@link #end}. */
	void drawBackground(float width, float height);
}
