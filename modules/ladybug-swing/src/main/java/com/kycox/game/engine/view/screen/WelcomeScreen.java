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
import java.util.stream.IntStream;

import com.kycox.game.tools.GameMainConstants;

/** Le message de bienvenue et les fantômes alignés dessous. */
final class WelcomeScreen implements GameScreen {
	/** Écart entre deux fantômes, en cases. */
	private static final int GHOST_SPACING_IN_BLOCKS = 2;
	/** Largeur de la rangée de fantômes, en cases (4 fantômes séparés d'une case). */
	private static final int ROW_WIDTH_IN_BLOCKS = 7;

	private final CharacterViews characters;
	private final CenteredText text;
	private final ScreenMessages messages;

	WelcomeScreen(CharacterViews characters, CenteredText text, ScreenMessages messages) {
		this.characters = characters;
		this.text = text;
		this.messages = messages;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		text.oneLine(g2d, frame, messages.get("welcome"));
		drawGhostRow(g2d, frame);
	}

	private void drawGhostRow(Graphics2D g2d, ScreenFrame frame) {
		var ghosts = frame.snapshot().ghosts();
		var block = GameMainConstants.BLOCK_SIZE;
		var firstX = frame.width() / 2 - (ROW_WIDTH_IN_BLOCKS * block) / 2;
		IntStream.range(0, ghosts.size())
		        .forEach(rank -> g2d.drawImage(characters.ghosts().getImage(ghosts.get(rank)),
		                firstX + rank * GHOST_SPACING_IN_BLOCKS * block, frame.middleY(), frame.observer()));
	}
}
