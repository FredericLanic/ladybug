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

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.tools.GameMainConstants;

/** Le menu d'accueil, dessiné d'après l'état de {@link DesktopMenu} : le titre, puis les entrées encadrées. */
final class MenuScreen {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final int LINE_SPACING = BLOCK * 3 / 2;
	/** Le titre est toujours au même endroit, au-dessus du milieu du labyrinthe : les entrées s'ouvrent dessous. */
	private static final int TITLE_ABOVE_MIDDLE = 6 * BLOCK + BLOCK / 2;
	private static final String TITLE = "Ladybug";
	private static final LadybugColor TITLE_LADYBUG_COLOR = LadybugColor.RED;
	/** Les cadres ne sont jamais plus étroits que cela, même autour d'un mot court. */
	private static final int MIN_BOX_WIDTH = 6 * BLOCK;
	private static final Color FAILURE = Color.red;
	private static final Color YELLOW = Color.yellow;
	private static final List<String> CREDIT_KEYS = List.of("credits.author", "credits.licence",
	        "credits.source.code", "credits.sounds");

	private final DesktopMenu menu;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final LocalPreferences preferences;
	private final LadybugView ladybug;
	private final EntryBox entryBox;
	private final ClickZones clickZones;

	MenuScreen(DesktopMenu menu, CenteredText text, ScreenMessages messages, LocalPreferences preferences,
	        LadybugView ladybug, ClickZones clickZones) {
		this.clickZones = clickZones;
		this.menu = menu;
		this.text = text;
		this.messages = messages;
		this.preferences = preferences;
		this.ladybug = ladybug;
		this.entryBox = new EntryBox(text);
	}

	void draw(Graphics2D g2d, ScreenFrame frame) {
		text.title(g2d, frame, TITLE, frame.middleY() - TITLE_ABOVE_MIDDLE,
		        ladybug.getStaticView(TITLE_LADYBUG_COLOR));
		drawLines(g2d, frame, switch (menu.screen()) {
		case MAIN -> mainLines();
		case SETTINGS -> settingsLines();
		case CREDITS -> creditsLines();
		case ONLINE -> onlineLines();
		case ONLINE_CODE -> codeLines();
		case ONLINE_STATUS -> statusLines();
		});
	}

	/** Ce qu'une ligne est : une entrée dans son cadre, ou un texte seul. */
	private enum Kind {
		/** Un texte seul, blanc. */
		PLAIN,
		/** Un message d'échec, en rouge. */
		FAILURE,
		/** Le code de session, avec la police du système : le code a des chiffres. */
		CODE,
		/** Une entrée qu'on peut choisir. */
		ENTRY,
		/** L'entrée choisie. */
		SELECTED_ENTRY,
		/** Une entrée qu'on ne peut pas choisir. */
		UNAVAILABLE_ENTRY;

		boolean isEntry() {
			return this == ENTRY || this == SELECTED_ENTRY || this == UNAVAILABLE_ENTRY;
		}

		EntryBox.State boxState() {
			return switch (this) {
			case SELECTED_ENTRY -> EntryBox.State.SELECTED;
			case UNAVAILABLE_ENTRY -> EntryBox.State.UNAVAILABLE;
			default -> EntryBox.State.AVAILABLE;
			};
		}
	}

	/**
	 * @param onHover ce que fait la souris qui arrive sur une entrée
	 * @param onClick ce que fait un clic sur une entrée
	 */
	private record Line(String text, Kind kind, Runnable onHover, Runnable onClick) {
		static Line plain(String text) {
			return new Line(text, Kind.PLAIN, ClickZones.NO_ACTION, ClickZones.NO_ACTION);
		}

		static Line of(String text, Kind kind) {
			return new Line(text, kind, ClickZones.NO_ACTION, ClickZones.NO_ACTION);
		}
	}

	private List<Line> mainLines() {
		var lines = Arrays.stream(DesktopMenu.Entry.values()).map(entry -> new Line(label(entry), kindOf(entry),
		        () -> menu.hover(entry), () -> menu.click(entry))).toList();
		var hint = preferences.isAtLeastOneXboxOneConnected() ? "f1OrViewForHelp" : "f1ForHelp";
		return append(lines, Line.plain(messages.get(hint)));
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

	private Kind kindOf(DesktopMenu.Entry entry) {
		if (!menu.isAvailable(entry)) {
			return Kind.UNAVAILABLE_ENTRY;
		}
		return entry == menu.selectedEntry() ? Kind.SELECTED_ENTRY : Kind.ENTRY;
	}

	private List<Line> settingsLines() {
		return Arrays.stream(DesktopMenu.Row.values()).map(row -> new Line(label(row),
		        row == menu.selectedRow() ? Kind.SELECTED_ENTRY : Kind.ENTRY, () -> menu.hover(row),
		        () -> menu.click(row))).toList();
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
		var lines = CREDIT_KEYS.stream().map(key -> Line.plain(messages.get(key))).toList();
		return append(lines, new Line(messages.get("menu.return"), Kind.SELECTED_ENTRY, ClickZones.NO_ACTION, menu::clickReturnOnCredits));
	}

	private List<Line> onlineLines() {
		return Arrays.stream(DesktopMenu.OnlineEntry.values())
		        .map(entry -> new Line(messages.get(switch (entry) {
		        case CREATE -> "menu.online.create";
		        case JOIN -> "menu.online.join";
		        case RETURN -> "menu.return";
		        }), entry == menu.selectedOnlineEntry() ? Kind.SELECTED_ENTRY : Kind.ENTRY, () -> menu.hover(entry),
		                () -> menu.click(entry))).toList();
	}

	private List<Line> codeLines() {
		return List.of(Line.plain(messages.get("menu.online.code")), Line.of(codeText(), Kind.CODE),
		        Line.plain(messages.get("menu.online.code.hint1")), Line.plain(messages.get("menu.online.code.hint2")));
	}

	/** Les cases séparées, celle du curseur entre crochets. */
	private String codeText() {
		var cells = menu.code().cells();
		var display = new StringBuilder();
		for (var i = 0; i < cells.length(); i++) {
			display.append(i == menu.code().cursor() ? "[" + cells.charAt(i) + "]" : " " + cells.charAt(i) + " ");
		}
		return display.toString();
	}

	private List<Line> statusLines() {
		var progress = menu.progress();
		var kind = progress.isFailure() ? Kind.FAILURE : Kind.PLAIN;
		var lines = new ArrayList<>(List.of(Line.of(messages.get(
		        "menu.online." + progress.name().toLowerCase(Locale.ROOT)), kind)));
		if (progress == OnlineProgress.CONNECTING) {
			lines.add(Line.plain(messages.get("menu.online.waking")));
		}
		return lines;
	}

	private static List<Line> append(List<Line> lines, Line last) {
		return Stream.concat(lines.stream(), Stream.of(last)).toList();
	}

	/** Les lignes, centrées autour du milieu du labyrinthe ; les entrées ont toutes le même cadre. */
	private void drawLines(Graphics2D g2d, ScreenFrame frame, List<Line> lines) {
		var top = frame.middleY() - (lines.size() - 1) * LINE_SPACING / 2;
		var boxWidth = boxWidth(frame, lines);
		for (var i = 0; i < lines.size(); i++) {
			drawLine(g2d, frame, lines.get(i), top + i * LINE_SPACING, boxWidth);
		}
	}

	private void drawLine(Graphics2D g2d, ScreenFrame frame, Line line, int baseline, int boxWidth) {
		switch (line.kind()) {
		case PLAIN -> text.line(g2d, frame, line.text(), baseline, Color.white);
		case FAILURE -> text.line(g2d, frame, line.text(), baseline, FAILURE);
		case CODE -> text.systemLine(g2d, frame, line.text(), baseline, YELLOW);
		case ENTRY, SELECTED_ENTRY, UNAVAILABLE_ENTRY -> drawEntry(g2d, frame, line, baseline, boxWidth);
		}
	}

	/** Le cadre de l'entrée, puis, si on peut la choisir, la zone où la souris la reconnaît. */
	private void drawEntry(Graphics2D g2d, ScreenFrame frame, Line line, int baseline, int boxWidth) {
		entryBox.draw(g2d, frame, line.text(), baseline, boxWidth, line.kind().boxState());
		if (line.kind() != Kind.UNAVAILABLE_ENTRY) {
			clickZones.add(entryBox.boundsOf(frame, baseline, boxWidth), line.onHover(), line.onClick());
		}
	}

	/** La largeur du plus large des textes encadrés, sans passer sous le minimum ni dépasser le labyrinthe. */
	private int boxWidth(ScreenFrame frame, List<Line> lines) {
		var widest = lines.stream().filter(line -> line.kind().isEntry()).mapToInt(line -> entryBox.widthFor(line.text()))
		        .max().orElse(0);
		return Math.min(frame.width() - 2 * BLOCK, Math.max(MIN_BOX_WIDTH, widest));
	}
}
