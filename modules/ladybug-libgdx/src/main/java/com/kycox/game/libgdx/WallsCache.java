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

import java.util.List;

import com.kycox.game.presentation.WallStroke;

/**
 * Les murs coûtent trop cher pour être tracés à chaque image : ils sont gardés dans une image de fond. Cette classe
 * décide quand la refaire.
 */
final class WallsCache {
	private record Drawing(List<WallStroke> walls, int pixelWidth) {
	}

	private Drawing drawn;

	/** @param redraw appelé si les murs ou leur taille à l'écran ont changé, ou si l'image est perdue */
	void refresh(List<WallStroke> walls, int pixelWidth, Runnable redraw) {
		var wanted = new Drawing(walls, pixelWidth);
		if (!wanted.equals(drawn)) {
			redraw.run();
			drawn = wanted;
		}
	}

	/** L'image est peut-être perdue : Android peut l'effacer pendant une mise en arrière-plan. */
	void invalidate() {
		drawn = null;
	}
}
