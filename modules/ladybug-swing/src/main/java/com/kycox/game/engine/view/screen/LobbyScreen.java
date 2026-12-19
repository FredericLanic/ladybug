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
import java.awt.Image;

import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.tools.GameMainConstants;

/** Le salon (20.3), dessiné à partir de sa seule photo. */
final class LobbyScreen implements GameScreen {
	private final CharacterViews characters;
	private final BodiesDrawing bodies;
	private final CenteredText text;
	private final ScreenMessages messages;

	LobbyScreen(CharacterViews characters, BodiesDrawing bodies, CenteredText text, ScreenMessages messages) {
		this.characters = characters;
		this.bodies = bodies;
		this.text = text;
		this.messages = messages;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		bodies.drawGhosts(g2d, frame);
		LobbyDrawing.draw(g2d, frame.snapshot().lobby(), messages::get, character -> imageOf(character, frame),
		        frame.width(), frame.height(), text.metrics());
	}

	/** Le dessin d'un personnage du salon : Ladybug, ou le fantôme dans sa couleur. */
	private Image imageOf(String character, ScreenFrame frame) {
		if ("Ladybug".equals(character)) {
			return characters.ladybug().getImage(GameMainConstants.POINT_RIGHT);
		}
		return frame.snapshot().ghosts().stream().filter(ghost -> ghost.name().equals(character)).findFirst()
		        .map(ghost -> GhostsBodyImages.of(ghost.color()).getImage()).orElse(null);
	}
}
