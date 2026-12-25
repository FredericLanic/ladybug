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

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;

/** Un choix parmi d'autres : « &lt;&lt; », le nom, puis « &gt;&gt; », que la souris peut cliquer. */
final class Selector {
	private static final int SIGN_WIDTH = 24;

	private final CenteredText text;
	private final ControlBox controlBox;
	private final ClickZones clickZones;

	/** @param text écrit avec la police des commandes */
	Selector(CenteredText text, ClickZones clickZones) {
		this.text = text;
		this.controlBox = new ControlBox(text);
		this.clickZones = clickZones;
	}

	void draw(Graphics2D g2d, Bounds area, String name, Runnable previous, Runnable next) {
		drawSign(g2d, new Bounds(area.x(), area.y(), SIGN_WIDTH, area.height()), "<<", previous);
		drawName(g2d, area, name);
		drawSign(g2d, new Bounds(area.x() + area.width() - SIGN_WIDTH, area.y(), SIGN_WIDTH, area.height()), ">>",
		        next);
	}

	private void drawName(Graphics2D g2d, Bounds area, String name) {
		var metrics = text.metrics();
		g2d.setFont(metrics.getFont());
		g2d.setColor(Color.white);
		g2d.drawString(name, area.x() + (area.width() - metrics.stringWidth(name)) / 2,
		        MenuLayout.baselineIn(metrics, area.y(), area.height()));
	}

	private void drawSign(Graphics2D g2d, Bounds bounds, String sign, Runnable action) {
		controlBox.draw(g2d, bounds, sign, ControlBox.State.NORMAL);
		clickZones.add(bounds, ClickZones.NO_ACTION, action);
	}
}
