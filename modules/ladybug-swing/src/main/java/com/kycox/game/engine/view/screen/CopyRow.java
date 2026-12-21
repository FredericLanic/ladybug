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
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.tools.GameMainConstants;

/**
 * Une ligne « à copier » de la salle en ligne, comme sur la page web : son nom, sa valeur, et un bouton qui la
 * copie. Le bouton montre une coche pendant la seconde qui suit la copie.
 */
final class CopyRow {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final int BUTTON_SIZE = 40;
	private static final int GAP = 16;
	private static final int ARC = 12;
	private static final int MIN_FONT_SIZE = 10;
	private static final BasicStroke FRAME_STROKE = new BasicStroke(3);
	private static final BasicStroke ICON_STROKE = new BasicStroke(2.5f, BasicStroke.CAP_ROUND,
	        BasicStroke.JOIN_ROUND);
	private static final Runnable NOTHING = () -> {
	};

	private final CenteredText text;
	private final ClickZones clickZones;
	private final CopyFeedback feedback;

	CopyRow(CenteredText text, ClickZones clickZones, CopyFeedback feedback) {
		this.text = text;
		this.clickZones = clickZones;
		this.feedback = feedback;
	}

	/**
	 * @param label         le nom de la ligne, centré au-dessus de la valeur
	 * @param value         ce qui est écrit et ce que copie le bouton ; un lien long rétrécit pour tenir
	 * @param labelBaseline la ligne de base du nom
	 * @param valueBaseline la ligne de base de la valeur
	 */
	void draw(Graphics2D g2d, ScreenFrame frame, String label, String value, CopyFeedback.Target target,
	        int labelBaseline, int valueBaseline) {
		text.line(g2d, frame, label, labelBaseline, Color.white);
		var font = fittedFont(g2d, value, frame.width() - 2 * BLOCK - GAP - BUTTON_SIZE);
		var metrics = g2d.getFontMetrics(font);
		var valueWidth = metrics.stringWidth(value);
		var left = (frame.width() - valueWidth - GAP - BUTTON_SIZE) / 2;
		g2d.setFont(font);
		g2d.setColor(Color.yellow);
		g2d.drawString(value, left, valueBaseline);
		var button = new ClickZones.Bounds(left + valueWidth + GAP, valueBaseline - metrics.getAscent() / 2 - BUTTON_SIZE / 2,
		        BUTTON_SIZE, BUTTON_SIZE);
		drawButton(g2d, button, feedback.justCopied(target));
		clickZones.add(button, NOTHING, () -> feedback.copy(target, value));
	}

	/** Une police du système assez petite pour que la valeur tienne dans {@code maxWidth}. */
	private Font fittedFont(Graphics2D g2d, String value, int maxWidth) {
		var size = text.metrics().getFont().getSize();
		var font = new Font(Font.MONOSPACED, Font.BOLD, size);
		while (size > MIN_FONT_SIZE && g2d.getFontMetrics(font).stringWidth(value) > maxWidth) {
			size--;
			font = new Font(Font.MONOSPACED, Font.BOLD, size);
		}
		return font;
	}

	private static void drawButton(Graphics2D g2d, ClickZones.Bounds button, boolean copied) {
		var previousStroke = g2d.getStroke();
		var previousAntialiasing = g2d.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2d.setStroke(FRAME_STROKE);
		g2d.setColor(EntryBox.FRAME);
		g2d.drawRoundRect(button.x(), button.y(), button.width(), button.height(), ARC, ARC);
		g2d.setStroke(ICON_STROKE);
		g2d.setColor(Color.white);
		if (copied) {
			drawCheck(g2d, button);
		} else {
			drawSheets(g2d, button);
		}
		g2d.setStroke(previousStroke);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, previousAntialiasing);
	}

	/** La coche : un trait court qui descend, puis un long qui remonte. */
	private static void drawCheck(Graphics2D g2d, ClickZones.Bounds button) {
		var x = button.x();
		var y = button.y();
		g2d.drawLine(x + 11, y + 21, x + 17, y + 28);
		g2d.drawLine(x + 17, y + 28, x + 30, y + 13);
	}

	/** Deux feuilles l'une sur l'autre : le symbole de la copie. */
	private static void drawSheets(Graphics2D g2d, ClickZones.Bounds button) {
		var x = button.x();
		var y = button.y();
		g2d.drawRoundRect(x + 16, y + 16, 14, 15, 4, 4);
		g2d.drawLine(x + 12, y + 24, x + 11, y + 24);
		g2d.drawLine(x + 11, y + 24, x + 11, y + 10);
		g2d.drawLine(x + 11, y + 10, x + 24, y + 10);
		g2d.drawLine(x + 24, y + 10, x + 24, y + 12);
	}
}
