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
package com.kycox.game.testutil;

import com.kycox.game.constant.game.GameStatus;

/**
 * Le niveau où relancer le robot après une fin de partie. Il ne suit que le jeu en
 * cours : la présentation, affichée ensuite, remet le numéro de niveau à 1.
 */
final class LevelToResume {
	private int level;

	LevelToResume(int startLevel) {
		level = startLevel;
	}

	void observe(GameStatus status, int displayedLevel) {
		if (status == GameStatus.IN_GAME) {
			level = displayedLevel;
		}
	}

	int level() {
		return level;
	}
}
