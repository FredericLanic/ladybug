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

import java.awt.Graphics2D;

/** Un écran de la vue, choisi selon l'état du jeu (pattern Strategy). */
@FunctionalInterface
public interface GameScreen {
	void draw(Graphics2D g2d, ScreenFrame frame);

	/**
	 * Un écran qui n'a pas besoin du labyrinthe derrière lui, comme le menu, le dit ici : la vue ne le dessine alors
	 * pas.
	 */
	default boolean showsMaze() {
		return true;
	}

	/**
	 * Un écran qui montre la poursuite du menu le dit ici : elle avance d'après l'heure, la vue le redessine donc
	 * aussi entre deux battements.
	 */
	default boolean showsChase() {
		return false;
	}
}
