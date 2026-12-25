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

import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.menu.ClickZones.Bounds;

/** Une ligne d'un cadre de salle : un nom à gauche, son nombre dans une petite zone à droite. */
final class CountRow {
	private static final int COUNT_WIDTH = 56;

	private final CenteredText text;
	private final ControlBox countBox;

	/** @param text écrit avec la police du menu */
	CountRow(CenteredText text) {
		this.text = text;
		this.countBox = new ControlBox(text.withFont(MenuLayout.CONTROL_FONT));
	}

	void draw(Graphics2D g2d, Bounds row, String label, int count) {
		var metrics = text.metrics();
		g2d.setFont(metrics.getFont());
		g2d.setColor(Color.white);
		g2d.drawString(label, row.x(), MenuLayout.baselineIn(metrics, row.y(), row.height()));
		countBox.draw(g2d, new Bounds(row.x() + row.width() - COUNT_WIDTH, row.y(), COUNT_WIDTH, row.height()),
		        Integer.toString(count), ControlBox.State.NORMAL);
	}
}
