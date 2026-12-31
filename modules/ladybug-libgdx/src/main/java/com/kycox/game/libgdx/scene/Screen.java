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
	 * La plus grande place aux proportions du jeu : centrée en largeur et calée en haut, sous l'encoche,
	 * pour laisser le bas de l'écran aux pouces.
	 */
	public ScreenArea fit(float worldWidth, float worldHeight) {
		var free = height - topInset;
		var scale = Math.min(width / worldWidth, free / worldHeight);
		var areaWidth = Math.round(worldWidth * scale);
		var areaHeight = Math.round(worldHeight * scale);
		return new ScreenArea((width - areaWidth) / 2, free - areaHeight, areaWidth, areaHeight);
	}
}
