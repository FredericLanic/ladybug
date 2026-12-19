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

import java.awt.Graphics2D;

/** I24 : dernier niveau réussi, la victoire et le score final. */
final class VictoryScreen implements GameScreen {
	private final CenteredText text;
	private final ScreenMessages messages;

	VictoryScreen(CenteredText text, ScreenMessages messages) {
		this.text = text;
		this.messages = messages;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		text.twoLines(g2d, frame, messages.get("victory"), messages.get("finalScore") + " " + frame.snapshot().score());
	}
}
