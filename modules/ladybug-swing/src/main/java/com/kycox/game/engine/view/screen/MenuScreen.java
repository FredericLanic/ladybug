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
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.tools.GameMainConstants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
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
		case ONLINE -> onlineLines();
		case ONLINE_CODE -> codeLines();
		case ONLINE_STATUS -> statusLines();
		});
	}

	/** @param system vrai pour une ligne écrite avec la police du système : le code de session a des chiffres */
	private record Line(String text, Color color, boolean system) {
		Line(String text, Color color) {
			this(text, color, false);
		}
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

	private List<Line> onlineLines() {
		return Arrays.stream(DesktopMenu.OnlineEntry.values())
		        .map(entry -> new Line(messages.get(switch (entry) {
		        case CREATE -> "menu.online.create";
		        case JOIN -> "menu.online.join";
		        case RETURN -> "menu.return";
		        }), entry == menu.selectedOnlineEntry() ? SELECTED : Color.white)).toList();
	}

	private List<Line> codeLines() {
		return List.of(new Line(messages.get("menu.online.code"), Color.white),
		        new Line(codeText(), SELECTED, true), new Line(messages.get("menu.online.code.hint1"), Color.white),
		        new Line(messages.get("menu.online.code.hint2"), Color.white));
	}

	/** Les cases séparées, celle du curseur entre crochets. */
	private String codeText() {
		var cells = menu.code().cells();
		var text = new StringBuilder();
		for (var i = 0; i < cells.length(); i++) {
			text.append(i == menu.code().cursor() ? "[" + cells.charAt(i) + "]" : " " + cells.charAt(i) + " ");
		}
		return text.toString();
	}

	private List<Line> statusLines() {
		var progress = menu.progress();
		var color = progress.isFailure() ? Color.red : Color.white;
		var lines = new ArrayList<>(List.of(new Line(messages.get(
		        "menu.online." + progress.name().toLowerCase(Locale.ROOT)), color)));
		if (progress == OnlineProgress.CONNECTING) {
			lines.add(new Line(messages.get("menu.online.waking"), Color.white));
		}
		return lines;
	}

	private static List<Line> append(List<Line> lines, Line last) {
		return Stream.concat(lines.stream(), Stream.of(last)).toList();
	}

	/** Les lignes, centrées autour du milieu du labyrinthe. */
	private void drawLines(Graphics2D g2d, ScreenFrame frame, List<Line> lines) {
		var top = frame.middleY() - (lines.size() - 1) * LINE_SPACING / 2;
		for (var i = 0; i < lines.size(); i++) {
			var line = lines.get(i);
			var baseline = top + i * LINE_SPACING;
			if (line.system()) {
				text.systemLine(g2d, frame, line.text(), baseline, line.color());
			} else {
				text.line(g2d, frame, line.text(), baseline, line.color());
			}
		}
	}
}
