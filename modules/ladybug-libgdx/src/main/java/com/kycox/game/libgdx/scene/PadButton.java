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

/** Un bouton arrondi sous le jeu. */
record PadButton(Point centre) {
	static final float HALF_WIDTH = 170;
	static final float HEIGHT = 64;
	private static final int BACKGROUND_COLOR = 0x24305c;
	private static final int TEXT_COLOR = 0xffffff;

	boolean contains(Point at) {
		return Math.abs(at.x() - centre.x()) <= HALF_WIDTH && Math.abs(at.y() - centre.y()) <= HEIGHT / 2;
	}

	/** Un trait épais aux bouts ronds sert de fond. */
	Stroke background() {
		var half = HALF_WIDTH - HEIGHT / 2;
		return new Stroke(new Segment(centre.x() - half, centre.y(), centre.x() + half, centre.y()), HEIGHT,
		        BACKGROUND_COLOR);
	}

	Label label(String text) {
		return new Label(text, centre.x(), centre.y(), TEXT_COLOR);
	}
}
