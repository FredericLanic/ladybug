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
package com.kycox.game.engine.controller;

/**
 * Lecture des manettes, appelée par la boucle du jeu avant chaque battement. La lecture
 * ne dépend pas d'une photo de la partie : elle marche aussi quand le jeu local ne bat
 * plus (partie en ligne).
 */
@FunctionalInterface
public interface PadPolling {
	/** Lit l'état des manettes et donne leurs ordres au jeu. */
	void poll();
}
