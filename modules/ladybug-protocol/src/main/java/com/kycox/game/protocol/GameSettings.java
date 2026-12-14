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
package com.kycox.game.protocol;

/**
 * Les réglages d'une partie, choisis dans « Paramètres ».
 *
 * @param litLamp    mode lampe : chacun ne voit qu'autour de son personnage ; sans effet en solo
 * @param startLevel le niveau de départ, 1 au moins (le serveur refuse au-delà du dernier)
 */
public record GameSettings(boolean litLamp, int startLevel) {
	public GameSettings {
		if (startLevel < 1) {
			throw new IllegalArgumentException("startLevel : 1 au moins, reçu " + startLevel);
		}
	}
}
