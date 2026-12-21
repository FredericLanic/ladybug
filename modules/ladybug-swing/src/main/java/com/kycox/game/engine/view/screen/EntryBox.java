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
import java.awt.RenderingHints;

import com.kycox.game.menu.ClickZones;

/**
 * Une entrée du menu dans son cadre, comme les boutons de la page web : un cadre bleu, et l'entrée choisie
 * remplie de bleu au lieu d'être écrite en jaune.
 */
final class EntryBox {
	/** Le bleu du cadre, celui du labyrinthe de la page web. */
	static final Color FRAME = new Color(0x6464ff);
	private static final Color UNAVAILABLE_FRAME = new Color(0x444444);
	private static final Color UNAVAILABLE_TEXT = new Color(0x888888);
	private static final BasicStroke FRAME_STROKE = new BasicStroke(2);
	private static final int ARC = 16;

	/** Ce que l'entrée montre d'elle-même. */
	enum State {
		/** Une entrée qu'on peut choisir. */
		AVAILABLE,
		/** L'entrée choisie : remplie. */
		SELECTED,
		/** Une entrée qu'on ne peut pas choisir : grisée. */
		UNAVAILABLE
	}

	private final CenteredText text;

	EntryBox(CenteredText text) {
		this.text = text;
	}

	/** Où est le cadre d'une entrée : le dessin le trace, et la souris y reconnaît l'entrée. */
	static ClickZones.Bounds boundsOf(ScreenFrame frame, int boxTop) {
		return new ClickZones.Bounds((frame.width() - MenuLayout.BOX_WIDTH) / 2, boxTop, MenuLayout.BOX_WIDTH,
		        MenuLayout.BOX_HEIGHT);
	}

	/** Le cadre, centré dans la zone de dessin, puis le texte au centre du cadre. */
	void draw(Graphics2D g2d, ScreenFrame frame, String label, int boxTop, State state) {
		var bounds = boundsOf(frame, boxTop);
		var previousStroke = g2d.getStroke();
		var previousAntialiasing = g2d.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		if (state == State.SELECTED) {
			g2d.setColor(FRAME);
			g2d.fillRoundRect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), ARC, ARC);
		}
		g2d.setStroke(FRAME_STROKE);
		g2d.setColor(state == State.UNAVAILABLE ? UNAVAILABLE_FRAME : FRAME);
		g2d.drawRoundRect(bounds.x(), bounds.y(), bounds.width(), bounds.height(), ARC, ARC);
		g2d.setStroke(previousStroke);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
		text.line(g2d, frame, label, MenuLayout.baselineIn(text.metrics(), boxTop),
		        state == State.UNAVAILABLE ? UNAVAILABLE_TEXT : Color.white);
	}
}
