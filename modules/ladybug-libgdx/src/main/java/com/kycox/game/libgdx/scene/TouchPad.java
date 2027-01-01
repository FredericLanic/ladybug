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

import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.tools.Position;

/**
 * La place des commandes au doigt. Quand il reste de la place sous le jeu, la croix est proposée, et un
 * bouton (provisoire) permet de passer au glissement et d'en revenir ; sinon le glissement seul marche.
 */
public final class TouchPad {
	private static final float MARGIN = 24;
	private static final float NEEDED_ROOM = PadButton.HEIGHT + 2 * DirectionCross.RADIUS + 3 * MARGIN;

	private final LadybugMessagesBundle messages;
	private final GameAudio audio;
	private final TouchControl swipe = new SwipeGesture();
	private boolean swipeChosen;
	/** Absents tant que l'écran n'a pas de place sous le jeu. */
	private DirectionCross cross;
	private PadButton controlButton;
	private PadButton soundButton;

	TouchPad(LadybugMessagesBundle messages, GameAudio audio) {
		this.messages = messages;
		this.audio = audio;
	}

	/**
	 * @param width       largeur du jeu
	 * @param gameHeight  hauteur prise par le jeu, bandeau compris
	 * @param worldHeight hauteur visible jusqu'au bas de l'écran
	 */
	public void layout(float width, float gameHeight, float worldHeight) {
		var free = worldHeight - gameHeight;
		if (free < NEEDED_ROOM) {
			controlButton = null;
			soundButton = null;
			cross = null;
			return;
		}
		var buttonsY = gameHeight + MARGIN + PadButton.HEIGHT / 2;
		controlButton = new PadButton(new Point(width / 4, buttonsY));
		soundButton = new PadButton(new Point(width * 3 / 4, buttonsY));
		var top = buttonsY + PadButton.HEIGHT / 2 + MARGIN;
		cross = new DirectionCross(new Point(width / 2, (top + worldHeight) / 2));
	}

	/** Actionne le bouton sous le doigt ; faux s'il n'y en a pas. */
	boolean pressButtonAt(Point at) {
		if (controlButton == null) {
			return false;
		}
		if (controlButton.contains(at)) {
			active().release();
			swipeChosen = !swipeChosen;
			return true;
		}
		if (soundButton.contains(at)) {
			audio.toggleMuted();
			return true;
		}
		return false;
	}

	Optional<Position> press(Point at) {
		return active().press(at);
	}

	Optional<Position> drag(Point at) {
		return active().drag(at);
	}

	void release() {
		active().release();
	}

	/** La croix, sauf si elle n'a pas la place ou si le joueur a choisi de glisser. */
	private TouchControl active() {
		return cross == null || swipeChosen ? swipe : cross;
	}

	public ControlsDrawing drawing() {
		if (controlButton == null) {
			return new ControlsDrawing(List.of(), List.of());
		}
		var controlName = messages.getMessage(active() == swipe ? "touch.swipe" : "touch.cross");
		var soundName = messages.getMessage(audio.isMuted() ? "touch.soundOff" : "touch.soundOn");
		var strokes = new ArrayList<>(List.of(controlButton.background(), soundButton.background()));
		strokes.addAll(active().drawing());
		return new ControlsDrawing(strokes, List.of(controlButton.label(controlName), soundButton.label(soundName)));
	}
}
