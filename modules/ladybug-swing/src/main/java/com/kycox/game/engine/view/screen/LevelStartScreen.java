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

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.snapshot.GameSnapshot;

/** Le début d'un niveau ; au départ d'une partie : le niveau, « prêt », puis 3, 2, 1. */
final class LevelStartScreen implements GameScreen {
	private final BodiesDrawing bodies;
	private final LadybugView ladybugView;
	private final CenteredText text;
	private final ScreenMessages messages;

	LevelStartScreen(BodiesDrawing bodies, LadybugView ladybugView, CenteredText text, ScreenMessages messages) {
		this.bodies = bodies;
		this.ladybugView = ladybugView;
		this.text = text;
		this.messages = messages;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		bodies.drawLadybugs(g2d, frame, ladybugView);
		bodies.drawGhosts(g2d, frame);
		text.oneLine(g2d, frame, lineOf(frame.snapshot()));
	}

	/** Les nombres sont en chiffres romains : la police du jeu dessine des figures à la place des chiffres. */
	private String lineOf(GameSnapshot snapshot) {
		return switch (snapshot.opening()) {
		case LEVEL, NONE -> messages.withRomanNumber("level", snapshot.numLevel());
		case READY -> messages.get("ready");
		case THREE -> "iii";
		case TWO -> "ii";
		case ONE -> "i";
		};
	}
}
