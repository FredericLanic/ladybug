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

/** « Reprendre la partie précédente ? » */
final class AskKeepPreviousLevelScreen implements GameScreen {
	private final BodiesDrawing bodies;
	private final CenteredText text;
	private final ScreenMessages messages;

	AskKeepPreviousLevelScreen(BodiesDrawing bodies, CenteredText text, ScreenMessages messages) {
		this.bodies = bodies;
		this.text = text;
		this.messages = messages;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		bodies.drawGhosts(g2d, frame);
		text.threeLines(g2d, frame, messages.get("continue"), messages.get("previousGame"), messages.get("yesNo"));
	}
}
