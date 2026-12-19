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
import java.util.List;

import com.kycox.game.preferences.LocalPreferences;

/** La présentation : l'aide demandée (clavier ou manette), sinon la touche pour commencer. */
final class PresentationScreen implements GameScreen {
	/** Aide du clavier, ligne par ligne (clés des messages). */
	private static final List<String> KEYBOARD_HELP_KEYS = List.of("help.keyboard.title", "help.keyboard.sound",
	        "help.keyboard.ladybug.skin", "help.keyboard.ghost.headband", "help.keyboard.ghost.hat",
	        "help.keyboard.lamp", "help.keyboard.camouflage", "help.keyboard.ladybug.move", "help.keyboard.ghost.move",
	        "help.keyboard.multi.player", "help.keyboard.pause", "help.keyboard.escape");
	/**
	 * Aide de la manette, ligne par ligne. Convention Xbox (20.1) : A = oui,
	 * B = non ; Menu (≡) et Affichage (⧉) sont dessinés.
	 */
	private static final List<String> XBOX_HELP_KEYS = List.of("help.xbox.title", "help.xbox.yes", "help.xbox.no",
	        "help.xbox.multi.player", "help.xbox.pause", "help.xbox.escape", "help.xbox.sound",
	        "help.xbox.ladybug.skin", "help.xbox.ghost.headband", "help.xbox.ghost.hat", "help.xbox.ladybug.move",
	        "help.xbox.ghost.move");

	private final BodiesDrawing bodies;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final LocalPreferences preferences;

	PresentationScreen(BodiesDrawing bodies, CenteredText text, ScreenMessages messages, LocalPreferences preferences) {
		this.bodies = bodies;
		this.text = text;
		this.messages = messages;
		this.preferences = preferences;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		bodies.drawGhosts(g2d, frame);
		if (preferences.isShowHelpForKeys()) {
			text.spreadLines(g2d, frame, messages.all(KEYBOARD_HELP_KEYS));
		} else if (preferences.isShowHelpForXboxes()) {
			text.spreadLines(g2d, frame, messages.all(XBOX_HELP_KEYS));
		} else if (preferences.isAtLeastOneXboxOneConnected()) {
			text.twoLines(g2d, frame, messages.get("sOrAToStart"), messages.get("f1OrViewForHelp"));
		} else {
			text.twoLines(g2d, frame, messages.get("sToStart"), messages.get("f1ForHelp"));
		}
	}
}
