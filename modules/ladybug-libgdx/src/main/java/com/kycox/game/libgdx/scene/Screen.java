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

/**
 * L'écran du poste, en pixels.
 *
 * @param topInset hauteur prise en haut par le matériel (encoche), 0 sur PC
 */
public record Screen(int width, int height, int topInset) {

	/**
	 * La place du jeu : le plus grand possible à ses proportions, centré en largeur et calé en haut, sous
	 * l'encoche. La vue descend jusqu'au bas de l'écran, laissé aux pouces.
	 */
	public ScreenArea fit(float gameWidth, float gameHeight) {
		var free = height - topInset;
		var scale = Math.min(width / gameWidth, free / gameHeight);
		var areaWidth = Math.round(gameWidth * scale);
		return new ScreenArea((width - areaWidth) / 2, 0, areaWidth, free, free / scale);
	}
}
