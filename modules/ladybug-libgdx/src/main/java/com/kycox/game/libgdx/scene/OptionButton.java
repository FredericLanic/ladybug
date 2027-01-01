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

/** Une icône ronde à côté de la croix. */
record OptionButton(Point centre) {
	static final float SIZE = 100;
	private static final int BACKGROUND_COLOR = 0x24305c;

	boolean contains(Point at) {
		return !centre.isFartherThan(SIZE / 2, at);
	}

	/** Un trait sans longueur aux bouts ronds fait le disque. */
	Stroke background() {
		return new Stroke(new Segment(centre.x(), centre.y(), centre.x(), centre.y()), SIZE, BACKGROUND_COLOR);
	}
}
