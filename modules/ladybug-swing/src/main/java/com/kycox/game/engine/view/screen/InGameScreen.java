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

/** La partie, selon l'état de Ladybug : mourante, morte (rien à dessiner) ou en jeu. */
final class InGameScreen implements GameScreen {
	private final CharacterViews characters;
	private final BodiesDrawing bodies;
	private final GamePopups popups;

	InGameScreen(CharacterViews characters, BodiesDrawing bodies, GamePopups popups) {
		this.characters = characters;
		this.bodies = bodies;
		this.popups = popups;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		switch (frame.snapshot().ladybug().status()) {
			case DYING -> drawDying(g2d, frame);
			case DEAD -> characters.dyingLadybug().init();
			default -> drawPlaying(g2d, frame);
		}
	}

	private void drawDying(Graphics2D g2d, ScreenFrame frame) {
		characters.dyingLadybug().inProgress(frame.snapshot().ladybug().agonyDuration());
		bodies.drawGhosts(g2d, frame);
		bodies.drawLadybug(g2d, frame, characters.dyingLadybug());
	}

	private void drawPlaying(Graphics2D g2d, ScreenFrame frame) {
		bodies.drawLadybug(g2d, frame, characters.ladybug());
		bodies.drawGhosts(g2d, frame);
		popups.draw(g2d, frame);
	}
}
