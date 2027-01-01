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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import com.kycox.game.tools.Position;

/**
 * La place des commandes au doigt : la croix sous le jeu, la pause à sa gauche et le son à sa droite. Sans
 * place sous le jeu, il n'y a rien à toucher : le clavier dirige.
 */
public final class TouchPad {
	private static final float MARGIN = 24;
	private static final float NEEDED_ROOM = 2 * DirectionCross.RADIUS + 2 * MARGIN;

	private final GameAudio audio;
	private final BooleanSupplier paused;
	private final Runnable togglePause;
	/** Absents tant que l'écran n'a pas de place sous le jeu. */
	private DirectionCross cross;
	private OptionButton pauseButton;
	private OptionButton soundButton;

	TouchPad(GameAudio audio, BooleanSupplier paused, Runnable togglePause) {
		this.audio = audio;
		this.paused = paused;
		this.togglePause = togglePause;
	}

	/**
	 * @param width       largeur du jeu
	 * @param gameHeight  hauteur prise par le jeu, bandeau compris
	 * @param worldHeight hauteur visible jusqu'au bas de l'écran
	 */
	public void layout(float width, float gameHeight, float worldHeight) {
		if (worldHeight - gameHeight < NEEDED_ROOM) {
			cross = null;
			pauseButton = null;
			soundButton = null;
			return;
		}
		var middle = (gameHeight + worldHeight) / 2;
		// chaque icône au milieu de la place laissée à côté de la croix
		var side = (width / 2 - DirectionCross.RADIUS) / 2;
		cross = new DirectionCross(new Point(width / 2, middle));
		pauseButton = new OptionButton(new Point(side, middle));
		soundButton = new OptionButton(new Point(width - side, middle));
	}

	/** Actionne l'icône sous le doigt ; faux s'il n'y en a pas. */
	boolean pressButtonAt(Point at) {
		if (cross == null) {
			return false;
		}
		if (pauseButton.contains(at)) {
			togglePause.run();
			return true;
		}
		if (soundButton.contains(at)) {
			audio.toggleMuted();
			return true;
		}
		return false;
	}

	Optional<Position> press(Point at) {
		return cross == null ? Optional.empty() : cross.press(at);
	}

	void release() {
		if (cross != null) {
			cross.release();
		}
	}

	public List<Stroke> drawing() {
		if (cross == null) {
			return List.of();
		}
		var strokes = new ArrayList<>(cross.drawing());
		strokes.add(pauseButton.background());
		strokes.addAll(paused.getAsBoolean() ? OptionIcons.play(pauseButton.centre())
		        : OptionIcons.pause(pauseButton.centre()));
		strokes.add(soundButton.background());
		strokes.addAll(OptionIcons.speaker(soundButton.centre(), audio.isMuted()));
		return strokes;
	}
}
