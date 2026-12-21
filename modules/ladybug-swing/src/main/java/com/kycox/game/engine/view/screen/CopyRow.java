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
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.menu.CopyFeedback;

/**
 * Une ligne « à copier » de la salle en ligne, comme sur la page web : son nom à gauche, sa valeur au milieu, et à
 * droite un bouton qui la copie. Le bouton montre une coche pendant la seconde qui suit la copie.
 */
final class CopyRow {
	private static final int BUTTON_SIZE = RoomFrame.ROW_HEIGHT;
	/** Les icônes sont dessinées pour un bouton de 40 pixels, puis réduites à la taille du bouton. */
	private static final double ICON_SCALE = BUTTON_SIZE / 40.0;
	private static final int GAP = 8;
	private static final int ARC = 12;
	private static final String ELLIPSIS = "…";
	private static final BasicStroke FRAME_STROKE = new BasicStroke(2);
	private static final BasicStroke ICON_STROKE = new BasicStroke(2.5f, BasicStroke.CAP_ROUND,
	        BasicStroke.JOIN_ROUND);

	private final CenteredText text;
	private final ClickZones clickZones;
	private final CopyFeedback feedback;

	CopyRow(CenteredText text, ClickZones clickZones, CopyFeedback feedback) {
		this.text = text;
		this.clickZones = clickZones;
		this.feedback = feedback;
	}

	/**
	 * @param row       la ligne, de la marge gauche à la marge droite du cadre
	 * @param label     le nom de la ligne, à gauche
	 * @param value     ce qui est écrit et ce que copie le bouton ; une valeur trop longue est coupée par « … »
	 * @param valueSize la taille de la valeur, en pixels
	 */
	void draw(Graphics2D g2d, Bounds row, String label, String value, CopyFeedback.Target target, int valueSize) {
		var baseline = MenuLayout.baselineIn(text.metrics(), row.y(), row.height());
		g2d.setFont(text.metrics().getFont());
		g2d.setColor(Color.white);
		g2d.drawString(label, row.x(), baseline);
		var button = new Bounds(row.x() + row.width() - BUTTON_SIZE, row.y(), BUTTON_SIZE, BUTTON_SIZE);
		var valueLeft = row.x() + text.metrics().stringWidth(label) + GAP;
		var valueWidth = button.x() - GAP - valueLeft;
		var font = new Font(Font.MONOSPACED, Font.BOLD, valueSize);
		var metrics = g2d.getFontMetrics(font);
		var shown = truncated(value, metrics, valueWidth);
		g2d.setFont(font);
		g2d.setColor(Color.yellow);
		g2d.drawString(shown, valueLeft + (valueWidth - metrics.stringWidth(shown)) / 2,
		        MenuLayout.baselineIn(metrics, row.y(), row.height()));
		drawButton(g2d, button, feedback.justCopied(target));
		clickZones.add(button, ClickZones.NO_ACTION, () -> feedback.copy(target, value));
	}

	/** La valeur, coupée par « … » si elle ne tient pas dans la place laissée. */
	private static String truncated(String value, FontMetrics metrics, int maxWidth) {
		var end = value.length();
		while (end > 1 && metrics.stringWidth(shortened(value, end)) > maxWidth) {
			end--;
		}
		return shortened(value, end);
	}

	private static String shortened(String value, int end) {
		return end == value.length() ? value : value.substring(0, end) + ELLIPSIS;
	}

	private static void drawButton(Graphics2D g2d, Bounds button, boolean copied) {
		SmoothEdges.draw(g2d, () -> {
			g2d.setStroke(FRAME_STROKE);
			g2d.setColor(EntryBox.FRAME);
			g2d.drawRoundRect(button.x(), button.y(), button.width(), button.height(), ARC, ARC);
			var previousTransform = g2d.getTransform();
			g2d.transform(AffineTransform.getTranslateInstance(button.x(), button.y()));
			g2d.scale(ICON_SCALE, ICON_SCALE);
			g2d.setStroke(ICON_STROKE);
			g2d.setColor(Color.white);
			if (copied) {
				drawCheck(g2d);
			} else {
				drawSheets(g2d);
			}
			g2d.setTransform(previousTransform);
		});
	}

	/** La coche : un trait court qui descend, puis un long qui remonte. */
	private static void drawCheck(Graphics2D g2d) {
		g2d.drawLine(11, 21, 17, 28);
		g2d.drawLine(17, 28, 30, 13);
	}

	/** Deux feuilles l'une sur l'autre : le symbole de la copie. */
	private static void drawSheets(Graphics2D g2d) {
		g2d.drawRoundRect(16, 16, 14, 15, 4, 4);
		g2d.drawLine(11, 24, 11, 10);
		g2d.drawLine(11, 10, 24, 10);
		g2d.drawLine(24, 10, 24, 12);
	}
}
