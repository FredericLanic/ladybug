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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.menu.ClickZones.Bounds;

/**
 * Un bouton, une liste ou un champ des cadres : un cadre bleu arrondi autour d'un texte, comme sur la page web.
 * Rempli de bleu quand il a la main, grisé quand on ne peut pas s'en servir.
 */
final class ControlBox {
	/** L'état d'un contrôle. */
	enum State {
		NORMAL, FOCUSED, DISABLED
	}

	/** La hauteur d'un contrôle, comme celle des boutons de la page web. */
	static final int HEIGHT = 28;
	private static final BasicStroke STROKE = new BasicStroke(2);
	private static final Color DISABLED_FRAME = new Color(0x444444);
	private static final Color DISABLED_TEXT = new Color(0x888888);
	private static final int ARC = 16;

	private final CenteredText text;

	/** @param text écrit avec la police des contrôles */
	ControlBox(CenteredText text) {
		this.text = text;
	}

	/** Les mesures de la police des contrôles. */
	java.awt.FontMetrics metrics() {
		return text.metrics();
	}

	void draw(Graphics2D g2d, Bounds bounds, String label, State state) {
		SmoothEdges.draw(g2d, () -> {
			if (state == State.FOCUSED) {
				g2d.setColor(EntryBox.FRAME);
				g2d.fillRoundRect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), ARC, ARC);
			}
			g2d.setStroke(STROKE);
			g2d.setColor(state == State.DISABLED ? DISABLED_FRAME : EntryBox.FRAME);
			g2d.drawRoundRect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), ARC, ARC);
		});
		var metrics = text.metrics();
		g2d.setFont(metrics.getFont());
		g2d.setColor(state == State.DISABLED ? DISABLED_TEXT : Color.white);
		g2d.drawString(label, bounds.x() + (bounds.width() - metrics.stringWidth(label)) / 2,
		        MenuLayout.baselineIn(metrics, bounds.y(), bounds.height()));
	}
}
