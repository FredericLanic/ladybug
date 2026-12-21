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
import java.awt.RenderingHints;

/** Dessine avec des bords lissés, puis rend le trait et le lissage tels qu'ils étaient. */
final class SmoothEdges {
	private SmoothEdges() {
	}

	static void draw(Graphics2D g2d, Runnable drawing) {
		var previousStroke = g2d.getStroke();
		var previousAntialiasing = g2d.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		drawing.run();
		g2d.setStroke(previousStroke);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
	}
}
