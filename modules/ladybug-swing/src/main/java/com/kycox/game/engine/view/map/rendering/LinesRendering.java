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
package com.kycox.game.engine.view.map.rendering;

import java.awt.BasicStroke;
import java.awt.Graphics2D;

import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.presentation.MazeOutline;
import com.kycox.game.presentation.WallStroke;
import com.kycox.game.presentation.WallStrokes;

/**
 * Rendu « traits fins » du labyrinthe : un contour de 2 pixels, des coins
 * arrondis et des murs prolongés jusqu'à leurs voisins. Les traits à dessiner
 * viennent de {@link WallStrokes} ; cette classe ne fait que les tracer.
 */
@GuiComponent
public class LinesRendering implements Rendering {
	private final MazeTheme theme;

	public LinesRendering(MazeTheme theme) {
		this.theme = theme;
	}

	@Override
	public void displayScreenBlockBorders(Graphics2D g2d, MazeOutline outline, int x, int y) {
		displayScreenBlockBorders(g2d, outline, x, y, theme.strokeWidth());
	}

	/**
	 * Comme {@link #displayScreenBlockBorders(Graphics2D, MazeOutline, int, int)}, avec une
	 * épaisseur de trait donnée : le dessin en tube repasse sur les mêmes traits avec des
	 * épaisseurs et des couleurs différentes.
	 */
	public void displayScreenBlockBorders(Graphics2D g2d, MazeOutline outline, int x, int y, int strokeWidth) {
		g2d.setStroke(new BasicStroke(strokeWidth));
		WallStrokes.of(outline, x, y).forEach(stroke -> draw(g2d, stroke));
	}

	private static void draw(Graphics2D g2d, WallStroke stroke) {
		switch (stroke) {
			case WallStroke.Line(var x1, var y1, var x2, var y2) -> g2d.drawLine(x1, y1, x2, y2);
			case WallStroke.Arc(var x, var y, var diameter, var start, var sweep) ->
				g2d.drawArc(x, y, diameter, diameter, start, sweep);
		}
	}
}
