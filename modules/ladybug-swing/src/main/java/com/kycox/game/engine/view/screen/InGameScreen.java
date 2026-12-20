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

import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.snapshot.LadybugSnapshot;

/**
 * La partie, chaque Ladybug selon son état : mourant, mort (pas dessiné) ou en jeu.
 * Quand ils sont tous morts, rien n'est dessiné.
 */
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
		var ladybugs = bodies.playersLast(frame.snapshot());
		ladybugs.stream().filter(ladybug -> ladybug.status() != LadybugStatus.DYING)
		        .forEach(ladybug -> characters.dyingLadybug().forget(ladybug.name()));
		var dying = ladybugs.stream().filter(ladybug -> ladybug.status() == LadybugStatus.DYING).toList();
		var playing = ladybugs.stream().filter(InGameScreen::isPlaying).toList();
		// en réseau, la lampe peut cacher les Ladybug encore en jeu : la partie continue
		var maybeHidden = !frame.snapshot().viewpoint().showsEveryone();
		if (!maybeHidden && dying.isEmpty() && playing.isEmpty()) {
			return;
		}
		playing.forEach(ladybug -> bodies.drawLadybug(g2d, ladybug,
		        characters.ladybug().getImage(ladybug.viewDirection(), ladybug.color()), frame.observer()));
		bodies.drawGhosts(g2d, frame);
		dying.forEach(ladybug -> bodies.drawLadybug(g2d, ladybug, characters.dyingLadybug().nextImage(ladybug),
		        frame.observer()));
		if (maybeHidden || !playing.isEmpty()) {
			popups.draw(g2d, frame);
		}
	}

	private static boolean isPlaying(LadybugSnapshot ladybug) {
		return ladybug.status() != LadybugStatus.DYING && ladybug.status() != LadybugStatus.DEAD;
	}
}
