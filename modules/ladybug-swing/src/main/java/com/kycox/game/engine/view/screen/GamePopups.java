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

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.function.Function;

import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import com.kycox.game.tools.GameMainConstants;

/** Les petits textes qui montent au-dessus de la partie : les points gagnés et « +1 VIE ». */
public final class GamePopups {
	/** Un message de points monte de ce nombre de pixels pendant son affichage, puis a disparu. */
	private static final int SCORE_MESSAGE_RISE = 24;
	private static final int HALF_BLOCK = GameMainConstants.BLOCK_SIZE / 2;

	private final Font font = new Font("CrackMan", Font.BOLD, 14);
	private final NewLifeEffect newLifeEffect;
	private final ScreenMessages messages;
	private final MazeTheme mazeTheme;
	private final Function<Font, FontMetrics> metricsOf;

	public GamePopups(NewLifeEffect newLifeEffect, ScreenMessages messages, MazeTheme mazeTheme,
	        Function<Font, FontMetrics> metricsOf) {
		this.newLifeEffect = newLifeEffect;
		this.messages = messages;
		this.mazeTheme = mazeTheme;
		this.metricsOf = metricsOf;
	}

	void draw(Graphics2D g2d, ScreenFrame frame) {
		drawScores(g2d, frame);
		frame.snapshot().playerLadybug().ifPresent(ladybug -> newLifeEffect.drawText(g2d, ladybug.position(),
		        () -> messages.get("newLife"), font, metricsOf.apply(font), mazeTheme.newLifeGold()));
	}

	/** Les points gagnés montent et s'effacent. */
	private void drawScores(Graphics2D g2d, ScreenFrame frame) {
		g2d.setColor(Color.WHITE);
		g2d.setFont(font);
		var metrics = metricsOf.apply(font);
		var previous = g2d.getComposite();
		for (ScoreMessageSnapshot message : frame.snapshot().scoreMessages()) {
			var x = message.position().x() + HALF_BLOCK - metrics.stringWidth(message.value()) / 2;
			var y = message.position().y() + HALF_BLOCK - (int) (message.progress() * SCORE_MESSAGE_RISE);
			g2d.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, 1 - message.progress()))));
			g2d.drawString(message.value() + message.messageType().getEndMessage(), x, y);
		}
		g2d.setComposite(previous);
	}
}
