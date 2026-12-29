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

/** La présentation : l'aide demandée (clavier ou manette), sinon le menu d'accueil et la poursuite qui passe au-dessus. */
final class PresentationScreen implements GameScreen {
	/** Aide du clavier, ligne par ligne (clés des messages). */
	private static final List<String> KEYBOARD_HELP_KEYS = List.of("help.keyboard.title", "help.keyboard.sound",
	        "help.keyboard.ladybug.skin", "help.keyboard.ghost.headband", "help.keyboard.ghost.hat",
	        "help.keyboard.lamp", "help.keyboard.camouflage", "help.keyboard.ladybug.move", "help.keyboard.ghost.move",
	        "help.keyboard.pause", "help.keyboard.escape");
	/**
	 * Aide de la manette, ligne par ligne. Convention Xbox (20.1) : A = oui,
	 * B = non ; Menu (≡) et Affichage (⧉) sont dessinés.
	 */
	private static final List<String> XBOX_HELP_KEYS = List.of("help.xbox.title", "help.xbox.yes", "help.xbox.no",
	        "help.xbox.pause", "help.xbox.escape", "help.xbox.in.game", "help.xbox.sound",
	        "help.xbox.ladybug.skin", "help.xbox.ghost.headband", "help.xbox.ghost.hat", "help.xbox.ladybug.move",
	        "help.xbox.ghost.move");

	private final BodiesDrawing bodies;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final LocalPreferences preferences;
	private final MenuScreen menuScreen;
	private final ChaseStrip chaseStrip;

	PresentationScreen(BodiesDrawing bodies, CenteredText text, ScreenMessages messages,
	        LocalPreferences preferences, MenuScreen menuScreen, ChaseStrip chaseStrip) {
		this.bodies = bodies;
		this.menuScreen = menuScreen;
		this.chaseStrip = chaseStrip;
		this.text = text;
		this.messages = messages;
		this.preferences = preferences;
	}

	/** Le menu est sur fond noir, comme la page web : pas de labyrinthe derrière lui. */
	@Override
	public boolean showsMaze() {
		return false;
	}

	/** La poursuite passe en haut du menu, pas sur les pages d'aide. */
	@Override
	public boolean showsChase() {
		return !preferences.isShowHelpForKeys() && !preferences.isShowHelpForXboxes();
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		if (showsChase()) {
			drawWanderingGhostsInDebugMode(g2d, frame);
			chaseStrip.draw(g2d, frame, MenuLayout.chaseTop(frame));
			menuScreen.draw(g2d, frame);
		} else {
			text.spreadLines(g2d, frame, messages.all(helpKeys()));
		}
	}

	/** L'aide demandée : celle du clavier l'emporte sur celle de la manette. */
	private List<String> helpKeys() {
		return preferences.isShowHelpForKeys() ? KEYBOARD_HELP_KEYS : XBOX_HELP_KEYS;
	}

	/** Les fantômes qui errent derrière le menu, avec leurs cercles d'attaque et leurs cibles : un outil de mise au point. */
	private void drawWanderingGhostsInDebugMode(Graphics2D g2d, ScreenFrame frame) {
		if (preferences.isDebugMode()) {
			bodies.drawGhosts(g2d, frame);
		}
	}
}
