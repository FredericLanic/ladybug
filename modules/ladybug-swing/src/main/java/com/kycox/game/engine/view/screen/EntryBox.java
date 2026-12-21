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

/**
 * Une entrée du menu dans son cadre, comme les boutons de la page web : un cadre bleu, et l'entrée choisie
 * remplie de bleu au lieu d'être écrite en jaune.
 */
final class EntryBox {
	/** Le bleu du cadre, celui du labyrinthe de la page web. */
	static final Color FRAME = new Color(0x6464ff);
	private static final Color UNAVAILABLE_FRAME = new Color(0x444444);
	private static final Color UNAVAILABLE_TEXT = new Color(0x888888);
	private static final BasicStroke FRAME_STROKE = new BasicStroke(3);
	private static final int PADDING_X = 24;
	private static final int PADDING_Y = 10;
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

	/** La largeur que prend le texte dans son cadre. */
	int widthFor(String label) {
		return text.metrics().stringWidth(label) + 2 * PADDING_X;
	}

	/**
	 * Le cadre, centré dans le labyrinthe, puis le texte au centre du cadre.
	 *
	 * @param width la largeur du cadre ; commune à toutes les entrées d'un écran
	 */
	void draw(Graphics2D g2d, ScreenFrame frame, String label, int baseline, int width, State state) {
		var metrics = text.metrics();
		var left = (frame.width() - width) / 2;
		var top = baseline - metrics.getAscent() - PADDING_Y;
		var height = metrics.getAscent() + metrics.getDescent() + 2 * PADDING_Y;
		var previousStroke = g2d.getStroke();
		var previousAntialiasing = g2d.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		if (state == State.SELECTED) {
			g2d.setColor(FRAME);
			g2d.fillRoundRect(left, top, width, height, ARC, ARC);
		}
		g2d.setStroke(FRAME_STROKE);
		g2d.setColor(state == State.UNAVAILABLE ? UNAVAILABLE_FRAME : FRAME);
		g2d.drawRoundRect(left, top, width, height, ARC, ARC);
		g2d.setStroke(previousStroke);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
		text.line(g2d, frame, label, baseline, state == State.UNAVAILABLE ? UNAVAILABLE_TEXT : Color.white);
	}
}
