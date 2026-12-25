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
import java.util.Optional;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;

/** Une ligne d'un cadre : un nom à gauche ; à droite, « − », le nombre, puis « + », que la souris peut cliquer. */
final class CountRow {
	private static final int SIGN_WIDTH = ControlBox.HEIGHT;
	private static final int COUNT_WIDTH = 56;
	private static final int GAP = 8;

	private final CenteredText text;
	private final ControlBox controlBox;
	private final ClickZones clickZones;

	/** @param text écrit avec la police du menu */
	CountRow(CenteredText text, ClickZones clickZones) {
		this.text = text;
		this.controlBox = new ControlBox(text.withFont(MenuLayout.CONTROL_FONT));
		this.clickZones = clickZones;
	}

	void draw(Graphics2D g2d, Bounds row, String label, Counter counter) {
		var metrics = text.metrics();
		g2d.setFont(metrics.getFont());
		g2d.setColor(Color.white);
		g2d.drawString(label, row.x(), MenuLayout.baselineIn(metrics, row.y(), row.height()));
		var plus = new Bounds(row.x() + row.width() - SIGN_WIDTH, row.y(), SIGN_WIDTH, row.height());
		var count = new Bounds(plus.x() - GAP - COUNT_WIDTH, row.y(), COUNT_WIDTH, row.height());
		var minus = new Bounds(count.x() - GAP - SIGN_WIDTH, row.y(), SIGN_WIDTH, row.height());
		drawSign(g2d, minus, "−", counter.decrease());
		controlBox.draw(g2d, count, Integer.toString(counter.value()), ControlBox.State.NORMAL);
		drawSign(g2d, plus, "+", counter.increase());
	}

	private void drawSign(Graphics2D g2d, Bounds bounds, String sign, Optional<Runnable> action) {
		controlBox.draw(g2d, bounds, sign, action.isPresent() ? ControlBox.State.NORMAL : ControlBox.State.DISABLED);
		action.ifPresent(click -> clickZones.add(bounds, ClickZones.NO_ACTION, click));
	}
}
