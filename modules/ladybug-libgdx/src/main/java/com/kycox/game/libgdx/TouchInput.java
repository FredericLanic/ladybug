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
package com.kycox.game.libgdx;

import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.kycox.game.libgdx.scene.Point;
import com.kycox.game.libgdx.scene.TouchCommands;

/**
 * Le premier doigt, ou la souris sur PC, ramené aux pixels du jeu. Les événements sont reçus un à un :
 * un geste commencé et fini entre deux images compte.
 */
final class TouchInput extends InputAdapter {
	private final TouchCommands commands;
	private final Viewport viewport;

	TouchInput(TouchCommands commands, Viewport viewport) {
		this.commands = commands;
		this.viewport = viewport;
	}

	@Override
	public boolean touchDown(int x, int y, int pointer, int button) {
		if (pointer == 0) {
			commands.press(inGame(x, y));
		}
		return true;
	}

	@Override
	public boolean touchDragged(int x, int y, int pointer) {
		if (pointer == 0) {
			commands.drag(inGame(x, y));
		}
		return true;
	}

	@Override
	public boolean touchUp(int x, int y, int pointer, int button) {
		if (pointer == 0) {
			commands.release();
		}
		return true;
	}

	@Override
	public boolean touchCancelled(int x, int y, int pointer, int button) {
		if (pointer == 0) {
			commands.cancel();
		}
		return true;
	}

	private Point inGame(int x, int y) {
		var world = viewport.unproject(new Vector2(x, y));
		return new Point(world.x, world.y);
	}
}
