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

import java.util.Optional;

import com.kycox.game.tools.Position;

/** Glisser le doigt, n'importe où ; plusieurs virages possibles sans le lever. */
final class SwipeGesture implements TouchControl {
	/** La longueur à partir de laquelle un mouvement est un ordre, et non un tremblement. */
	static final float THRESHOLD = 36;

	private Point anchor;

	@Override
	public Optional<Position> press(Point at) {
		anchor = at;
		return Optional.empty();
	}

	@Override
	public Optional<Position> drag(Point at) {
		if (anchor == null) {
			return Optional.empty();
		}
		var dx = at.x() - anchor.x();
		var dy = at.y() - anchor.y();
		if (Math.max(Math.abs(dx), Math.abs(dy)) < THRESHOLD) {
			return Optional.empty();
		}
		anchor = at;
		return Optional.of(Directions.of(dx, dy));
	}

	@Override
	public void release() {
		anchor = null;
	}
}
