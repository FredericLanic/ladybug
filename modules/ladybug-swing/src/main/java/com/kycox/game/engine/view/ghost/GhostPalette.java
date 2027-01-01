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
package com.kycox.game.engine.view.ghost;

import com.kycox.game.body.ghost.GhostColor;

import java.awt.Color;

/**
 * Couleur d'affichage d'un fantôme (mode debug, mini-carte, vue à la première personne). Avant,
 * cette correspondance était écrite en dur dans le panneau de debug.
 */
public final class GhostPalette {
	/** Les teintes pastel des images des fantômes. */
	private static final Color RED = new Color(0xF47176);
	private static final Color PINK = new Color(0xE9C3F0);
	private static final Color ORANGE = new Color(0xF1BF77);
	private static final Color CYAN = new Color(0x81D5D2);

	private GhostPalette() {
	}

	/** Couleur du fantôme dans le debug ; blanc si elle n'est pas connue (étape 6.6). */
	public static Color of(GhostColor color) {
		if (color == null) {
			return Color.WHITE;
		}
		return switch (color) {
			case RED -> RED;
			case PINK -> PINK;
			case ORANGE -> ORANGE;
			case CYAN -> CYAN;
		};
	}
}
