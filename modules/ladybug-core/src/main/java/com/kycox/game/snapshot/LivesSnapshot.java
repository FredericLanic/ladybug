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
package com.kycox.game.snapshot;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;

/**
 * Les vies d'un joueur, telles que le bandeau les affiche. Elles sont à part des
 * personnages : en réseau, avec la lampe, un personnage caché n'est pas envoyé,
 * mais ses vies restent affichées.
 */
public sealed interface LivesSnapshot {

	String name();

	int leftLifes();

	record OfLadybug(String name, LadybugColor color, int leftLifes) implements LivesSnapshot {
	}

	record OfGhost(String name, GhostColor color, int leftLifes) implements LivesSnapshot {
	}
}
