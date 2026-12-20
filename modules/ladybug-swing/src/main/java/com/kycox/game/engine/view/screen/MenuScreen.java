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

import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.tools.GameMainConstants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** Le menu d'accueil, dessiné d'après l'état de {@link DesktopMenu}. */
final class MenuScreen {
	private static final int LINE_SPACING = GameMainConstants.BLOCK_SIZE * 3 / 2;
	private static final Color SELECTED = Color.yellow;
	private static final Color UNAVAILABLE = Color.gray;
	private static final List<String> CREDIT_KEYS = List.of("credits.author", "credits.licence",
	        "credits.source.code", "credits.sounds");

	private final DesktopMenu menu;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final LocalPreferences preferences;

	MenuScreen(DesktopMenu menu, CenteredText text, ScreenMessages messages, LocalPreferences preferences) {
		this.menu = menu;
		this.text = text;
		this.messages = messages;
		this.preferences = preferences;
	}

	void draw(Graphics2D g2d, ScreenFrame frame) {
		drawLines(g2d, frame, switch (menu.screen()) {
		case MAIN -> mainLines();
		case SETTINGS -> settingsLines();
		case CREDITS -> creditsLines();
		});
	}

	private record Line(String text, Color color) {
	}

	private List<Line> mainLines() {
		var lines = Arrays.stream(DesktopMenu.Entry.values())
		        .map(entry -> new Line(label(entry), colorOf(entry))).toList();
		var hint = preferences.isAtLeastOneXboxOneConnected() ? "f1OrViewForHelp" : "f1ForHelp";
		return append(lines, new Line(messages.get(hint), Color.white));
	}

	private String label(DesktopMenu.Entry entry) {
		return messages.get(switch (entry) {
		case SOLO -> "menu.solo";
		case LOCAL_MULTIPLAYER -> "menu.multiplayer.local";
		case WEB_MULTIPLAYER -> "menu.multiplayer.web";
		case SETTINGS -> "menu.settings";
		case CREDITS -> "menu.credits";
		});
	}

	private Color colorOf(DesktopMenu.Entry entry) {
		if (!menu.isAvailable(entry)) {
			return UNAVAILABLE;
		}
		return entry == menu.selectedEntry() ? SELECTED : Color.white;
	}

	private List<Line> settingsLines() {
		return Arrays.stream(DesktopMenu.Row.values())
		        .map(row -> new Line(label(row), row == menu.selectedRow() ? SELECTED : Color.white)).toList();
	}

	private String label(DesktopMenu.Row row) {
		var settings = menu.settings();
		return switch (row) {
		case LIT_LAMP -> messages.get("menu.lamp") + " " + messages.get(settings.litLamp() ? "menu.on" : "menu.off");
		case START_LEVEL -> messages.withRomanNumber("menu.start.level", settings.startLevel());
		case LADYBUG_COUNT -> messages.withRomanNumber("menu.ladybugs", settings.ladybugCount());
		case RETURN -> messages.get("menu.return");
		};
	}

	private List<Line> creditsLines() {
		var lines = CREDIT_KEYS.stream().map(key -> new Line(messages.get(key), Color.white)).toList();
		return append(lines, new Line(messages.get("menu.return"), SELECTED));
	}

	private static List<Line> append(List<Line> lines, Line last) {
		return Stream.concat(lines.stream(), Stream.of(last)).toList();
	}

	/** Les lignes, centrées autour du milieu du labyrinthe. */
	private void drawLines(Graphics2D g2d, ScreenFrame frame, List<Line> lines) {
		var top = frame.middleY() - (lines.size() - 1) * LINE_SPACING / 2;
		for (var i = 0; i < lines.size(); i++) {
			text.line(g2d, frame, lines.get(i).text(), top + i * LINE_SPACING, lines.get(i).color());
		}
	}
}
