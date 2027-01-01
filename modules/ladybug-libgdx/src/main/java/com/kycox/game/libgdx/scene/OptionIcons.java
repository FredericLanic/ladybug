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

import java.util.List;
import java.util.stream.Stream;

/** Les dessins des icônes, en traits autour de leur centre. */
final class OptionIcons {
	private static final float WIDTH = 7;
	private static final int COLOR = 0xffffff;

	private OptionIcons() {
	}

	/** Un haut-parleur, suivi de ses ondes, ou d'une croix quand le son est coupé. */
	static List<Stroke> speaker(Point centre, boolean muted) {
		var body = Stream.of(line(centre, -24, -8, -14, -8), line(centre, -24, 8, -14, 8), line(centre, -24, -8, -24, 8),
		        line(centre, -14, -8, 0, -20), line(centre, -14, 8, 0, 20), line(centre, 0, -20, 0, 20));
		var sound = muted ? Stream.of(line(centre, 10, -10, 26, 10), line(centre, 10, 10, 26, -10))
		        : Stream.of(line(centre, 11, -9, 14, 0), line(centre, 14, 0, 11, 9), line(centre, 20, -17, 27, 0),
		                line(centre, 27, 0, 20, 17));
		return Stream.concat(body, sound).toList();
	}

	static List<Stroke> pause(Point centre) {
		return List.of(line(centre, -10, -18, -10, 18), line(centre, 10, -18, 10, 18));
	}

	/** Le triangle qui reprend la partie. */
	static List<Stroke> play(Point centre) {
		return List.of(line(centre, -11, -19, 18, 0), line(centre, 18, 0, -11, 19), line(centre, -11, 19, -11, -19));
	}

	private static Stroke line(Point centre, float x1, float y1, float x2, float y2) {
		return new Stroke(new Segment(centre.x() + x1, centre.y() + y1, centre.x() + x2, centre.y() + y2), WIDTH, COLOR);
	}
}
