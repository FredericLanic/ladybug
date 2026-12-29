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
import java.awt.Graphics2D;

import com.kycox.game.tools.GameMainConstants;

/** I24 : dernier niveau réussi, la victoire et le score final. */
final class VictoryScreen implements GameScreen {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** La police du jeu n'a pas de chiffres : le score s'écrit avec une police ordinaire. */
	private static final Font SCORE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 34);

	private final CenteredText title;
	private final CenteredText score;
	private final ScreenMessages messages;

	VictoryScreen(CenteredText text, ScreenMessages messages) {
		this.title = text;
		this.score = text.withFont(SCORE_FONT);
		this.messages = messages;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		title.line(g2d, frame, messages.get("victory"), frame.middleY() - BLOCK, Color.white);
		score.line(g2d, frame, messages.withNumber("finalScore", frame.snapshot().score()), frame.middleY() + BLOCK,
		        Color.white);
	}
}
