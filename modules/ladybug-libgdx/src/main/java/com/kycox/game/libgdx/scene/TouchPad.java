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
	private static final float BUTTON_HALF_WIDTH = 170;
	private static final float BUTTON_HEIGHT = 64;
	private static final float MARGIN = 24;
	private static final float NEEDED_ROOM = BUTTON_HEIGHT + 2 * DirectionCross.RADIUS + 3 * MARGIN;
	private static final int BUTTON_COLOR = 0x24305c;
	private static final int TEXT_COLOR = 0xffffff;

	private final LadybugMessagesBundle messages;
	private final TouchControl swipe = new SwipeGesture();
	private boolean swipeChosen;
	/** Absents tant que l'écran n'a pas de place sous le jeu. */
	private DirectionCross cross;
	private Point button;

	TouchPad(LadybugMessagesBundle messages) {
		this.messages = messages;
	}

	/**
	 * @param width       largeur du jeu
	 * @param gameHeight  hauteur prise par le jeu, bandeau compris
	 * @param worldHeight hauteur visible jusqu'au bas de l'écran
	 */
	public void layout(float width, float gameHeight, float worldHeight) {
		var free = worldHeight - gameHeight;
		if (free < NEEDED_ROOM) {
			button = null;
			cross = null;
			return;
		}
		button = new Point(width / 2, gameHeight + MARGIN + BUTTON_HEIGHT / 2);
		var top = button.y() + BUTTON_HEIGHT / 2 + MARGIN;
		cross = new DirectionCross(new Point(width / 2, (top + worldHeight) / 2));
	}

	/** Change de commande si le doigt est sur le bouton. */
	boolean toggleAt(Point at) {
		if (button == null || Math.abs(at.x() - button.x()) > BUTTON_HALF_WIDTH
		        || Math.abs(at.y() - button.y()) > BUTTON_HEIGHT / 2) {
			return false;
		}
		active().release();
		swipeChosen = !swipeChosen;
		return true;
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
		if (button == null) {
			return new ControlsDrawing(List.of(), List.of());
		}
		var half = BUTTON_HALF_WIDTH - BUTTON_HEIGHT / 2;
		var background = new Stroke(new Segment(button.x() - half, button.y(), button.x() + half, button.y()),
		        BUTTON_HEIGHT, BUTTON_COLOR);
		var name = messages.getMessage(active() == swipe ? "touch.swipe" : "touch.cross");
		var strokes = new ArrayList<>(List.of(background));
		strokes.addAll(active().drawing());
		return new ControlsDrawing(strokes, List.of(new Label(name, button.x(), button.y(), TEXT_COLOR)));
	}
}
