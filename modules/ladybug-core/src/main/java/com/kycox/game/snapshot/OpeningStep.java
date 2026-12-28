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

/**
 * Ce que les écrans écrivent au départ d'une partie, une étape après l'autre et dans cet ordre :
 * le niveau, « prêt », puis le décompte. Les personnages partent après la dernière.
 */
public enum OpeningStep {
	LEVEL, READY, THREE, TWO, ONE,
	/** Hors du départ d'une partie. */
	NONE;

	/** La durée de chaque étape. */
	public static final long STEP_MILLISECONDS = 1000;

	/** @return la durée du départ entier : toutes les étapes sauf {@link #NONE} */
	public static long totalMilliseconds() {
		return NONE.ordinal() * STEP_MILLISECONDS;
	}
}
