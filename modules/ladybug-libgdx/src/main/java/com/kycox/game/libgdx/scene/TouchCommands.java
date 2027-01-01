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
package com.kycox.game.libgdx.scene;

import java.util.Optional;

import com.kycox.game.input.InputSource;
import com.kycox.game.tools.Position;

/**
 * Ce que veut dire un doigt, selon le moment de la partie. Un seul doigt à la fois. Reprendre et rejouer
 * attendent que le doigt se lève sans avoir glissé : un geste du système, annulé, ne fait rien.
 */
public final class TouchCommands {
	/** Au-delà de cette longueur, le doigt n'a pas touché : il a glissé. */
	static final float TAP_SLOP = 36;

	private final GameSession session;
	private final TouchPad pad;
	/** Le geste en cours dirige Ladybug. */
	private boolean steering;
	/** Où le doigt s'est posé, tant que son geste peut encore être un simple toucher ; sinon {@code null}. */
	private Point tapStart;

	public TouchCommands(GameSession session) {
		this.session = session;
		this.pad = session.touchPad();
	}

	public void press(Point at) {
		if (pad.pressButtonAt(at)) {
			return;
		}
		if (session.isPaused() || !session.isPlaying()) {
			tapStart = at;
		} else {
			steering = true;
			turn(pad.press(at));
		}
	}

	public void drag(Point at) {
		if (tapStart != null && tapStart.isFartherThan(TAP_SLOP, at)) {
			tapStart = null;
		}
		if (steering) {
			turn(pad.press(at));
		}
	}

	/** Le doigt se lève : un simple toucher reprend la partie, ou en lance une. */
	public void release() {
		if (tapStart != null) {
			session.confirm();
		}
		cancel();
	}

	/** Abandonne le geste en cours : il ne dirige, ne reprend et ne relance plus rien. */
	public void cancel() {
		tapStart = null;
		steering = false;
		pad.release();
	}

	private void turn(Optional<Position> direction) {
		direction.ifPresent(requested -> session.turn(requested, InputSource.TOUCH));
	}
}
