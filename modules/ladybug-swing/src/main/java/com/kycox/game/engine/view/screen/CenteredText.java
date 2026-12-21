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
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.util.function.Function;

import com.kycox.game.tools.GameMainConstants;

/** Les messages écrits au milieu du labyrinthe : leur couleur, leur police et leur place. */
public final class CenteredText {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** Des lignes nombreuses se répartissent sur cette hauteur, en cases. */
	private static final double SPREAD_HEIGHT_IN_BLOCKS = 13.0;
	/** Un titre est écrit dans une police plus grande que celle des messages, de ce rapport. */
	private static final float TITLE_SCALE = 1.8f;
	/** L'espace entre un titre et l'image qui le suit. */
	private static final int TITLE_GAP = 16;

	private final Font font;
	private final Function<Font, FontMetrics> metricsOf;

	public CenteredText(Font font, Function<Font, FontMetrics> metricsOf) {
		this.font = font;
		this.metricsOf = metricsOf;
	}

	/** Les mesures de la police des messages. */
	public FontMetrics metrics() {
		return metricsOf.apply(font);
	}

	/** Une ligne, juste au-dessus du milieu. */
	public void oneLine(Graphics2D g2d, ScreenFrame frame, String text) {
		var metrics = useStyle(g2d);
		g2d.drawString(text, centeredX(frame, metrics.stringWidth(text)), frame.middleY() - BLOCK);
	}

	/** Une ligne à la hauteur et de la couleur voulues, symboles de manette compris. */
	public void line(Graphics2D g2d, ScreenFrame frame, String line, int baseline, Color color) {
		var metrics = useStyle(g2d);
		g2d.setColor(color);
		drawWithPadIcons(g2d, frame, line, baseline, metrics);
	}

	/**
	 * Une ligne écrite avec une police du système, pour ce que la police du jeu ne sait pas dessiner (les
	 * chiffres du code de session).
	 */
	public void systemLine(Graphics2D g2d, ScreenFrame frame, String line, int baseline, Color color) {
		var systemFont = new Font(Font.MONOSPACED, Font.BOLD, font.getSize());
		g2d.setFont(systemFont);
		g2d.setColor(color);
		var width = g2d.getFontMetrics(systemFont).stringWidth(line);
		g2d.drawString(line, centeredX(frame, width), baseline);
	}

	/**
	 * Un titre en grandes lettres, suivi d'une image, le tout centré.
	 *
	 * @param baseline la ligne de base du texte ; l'image est posée sur la même ligne
	 */
	public void title(Graphics2D g2d, ScreenFrame frame, String title, int baseline, Image icon) {
		var titleFont = font.deriveFont(font.getSize() * TITLE_SCALE);
		var titleMetrics = metricsOf.apply(titleFont);
		var textWidth = titleMetrics.stringWidth(title);
		var iconWidth = icon.getWidth(null);
		var iconHeight = icon.getHeight(null);
		var left = centeredX(frame, textWidth + TITLE_GAP + iconWidth);
		g2d.setFont(titleFont);
		g2d.setColor(Color.white);
		g2d.drawString(title, left, baseline);
		g2d.drawImage(icon, left + textWidth + TITLE_GAP, baseline - iconHeight + titleMetrics.getDescent(),
		        frame.observer());
	}

	/** Deux lignes autour du milieu, symboles de manette compris. */
	public void twoLines(Graphics2D g2d, ScreenFrame frame, String line1, String line2) {
		var metrics = useStyle(g2d);
		drawWithPadIcons(g2d, frame, line1, frame.middleY() - BLOCK, metrics);
		drawWithPadIcons(g2d, frame, line2, frame.middleY() + BLOCK, metrics);
	}

	/**
	 * Des lignes réparties sur la même hauteur quel que soit leur nombre (3.5.3c),
	 * pour les écrans d'aide.
	 */
	public void spreadLines(Graphics2D g2d, ScreenFrame frame, String... lines) {
		var metrics = useStyle(g2d);
		var top = frame.height() / 2.0 - SPREAD_HEIGHT_IN_BLOCKS / 2 * BLOCK;
		var gap = lines.length > 1 ? SPREAD_HEIGHT_IN_BLOCKS * BLOCK / (lines.length - 1) : 0;
		for (var i = 0; i < lines.length; i++) {
			drawWithPadIcons(g2d, frame, lines[i], (int) (top + i * gap), metrics);
		}
	}

	private FontMetrics useStyle(Graphics2D g2d) {
		g2d.setColor(Color.white);
		g2d.setFont(font);
		return metrics();
	}

	private static void drawWithPadIcons(Graphics2D g2d, ScreenFrame frame, String line, int baseline,
	        FontMetrics metrics) {
		PadIcons.draw(g2d, line, centeredX(frame, PadIcons.width(line, metrics)), baseline, metrics);
	}

	private static int centeredX(ScreenFrame frame, int textWidth) {
		return (frame.width() - textWidth) / 2;
	}
}
