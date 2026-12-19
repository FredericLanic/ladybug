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
import java.util.function.Supplier;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * L'effet « vie gagnée » : murs dorés qui clignotent et texte « +1 VIE » qui
 * monte et s'efface.
 *
 * <p>Il est décompté à la réception de chaque photo, et non au dessin : le signal
 * « vie gagnée » ne dure qu'un battement et pouvait tomber entre deux dessins
 * (D25).
 */
public final class NewLifeEffect {
	/** Les murs restent dorés 4 battements, puis normaux 4 battements, etc. */
	private static final int BLINK_BEATS = 4;
	/** Le texte monte de ce nombre de pixels par battement. */
	private static final int TEXT_RISE = 1;

	/** Durée de l'effet (celle du son), en millisecondes. */
	private long durationInMillis;
	private long beatsLeft;
	/** Durée totale de l'effet en cours, en battements. */
	private long totalBeats;

	public void setDuration(long millis) {
		durationInMillis = millis;
	}

	/**
	 * Un battement de jeu : une vie gagnée lance l'effet pour la durée du son ;
	 * sinon, un battement de moins (un battement = {@link GameMainConstants#PACE}
	 * ms).
	 */
	public void beat(boolean newLife) {
		if (newLife) {
			totalBeats = Math.max(1, (durationInMillis + GameMainConstants.PACE - 1) / GameMainConstants.PACE);
			beatsLeft = totalBeats;
		} else if (beatsLeft > 0) {
			beatsLeft--;
		}
	}

	/** Vrai pendant toute la durée de l'effet. */
	public boolean isOn() {
		return beatsLeft > 0;
	}

	/** Vrai pendant les phases allumées du clignotement : murs dorés. */
	public boolean isWallHighlightOn() {
		return isOn() && (elapsedBeats() / BLINK_BEATS) % 2 == 0;
	}

	/** Le texte doré au-dessus de cette position, tant que l'effet dure. */
	public void drawText(Graphics2D g2d, Position position, Supplier<String> message, Font font, FontMetrics metrics,
	        Color gold) {
		if (!isOn()) {
			return;
		}
		var text = message.get();
		var x = position.x() + GameMainConstants.BLOCK_SIZE / 2 - metrics.stringWidth(text) / 2;
		var y = position.y() - (int) (elapsedBeats() * TEXT_RISE);
		var previous = g2d.getComposite();
		g2d.setComposite(AlphaComposite.SrcOver.derive((float) beatsLeft / totalBeats));
		g2d.setFont(font);
		g2d.setColor(gold);
		g2d.drawString(text, x, y);
		g2d.setComposite(previous);
	}

	private long elapsedBeats() {
		return totalBeats - beatsLeft;
	}
}
