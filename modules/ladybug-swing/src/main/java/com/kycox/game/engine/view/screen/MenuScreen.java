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

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.preferences.LocalPreferences;

/** Le menu d'accueil, dessiné d'après l'état de {@link DesktopMenu} : le titre, puis les entrées encadrées. */
final class MenuScreen {
	private static final String TITLE = "Ladybug";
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
	private final OnlineForm onlineForm;

	MenuScreen(DesktopMenu menu, CenteredText text, ScreenMessages messages, LocalPreferences preferences,
	        LadybugView ladybug, ClickZones clickZones) {
		this.clickZones = clickZones;
		this.menu = menu;
		this.text = text.withFont(MenuLayout.TEXT_FONT);
		this.messages = messages;
		this.preferences = preferences;
		this.ladybug = ladybug;
		this.entryBox = new EntryBox(this.text);
		this.onlineForm = new OnlineForm(menu, this.text, messages, clickZones);
	}

	void draw(Graphics2D g2d, ScreenFrame frame) {
		text.title(g2d, frame, TITLE, MenuLayout.titleBaseline(frame),
		        ladybug.getStaticView(ChaseStrip.MENU_LADYBUG_COLOR));
		if (menu.screen() == DesktopMenu.Screen.ONLINE_CODE) {
			drawLines(g2d, frame, codeLines());
			return;
		}
		drawMenu(g2d, frame);
	}

	/** Les entrées l'une sous l'autre ; la partie ouverte s'insère juste sous l'entrée qui l'ouvre. */
	private void drawMenu(Graphics2D g2d, ScreenFrame frame) {
		var top = MenuLayout.firstBoxTop(frame);
		for (var entry : DesktopMenu.Entry.values()) {
			drawLine(g2d, frame, entryLine(entry), top);
			top = MenuLayout.boxTopFrom(top, 1);
			if (opens(entry)) {
				top = drawOpenPart(g2d, frame, entry, top + MenuLayout.SECTION_GAP) + MenuLayout.SECTION_GAP;
			}
		}
		if (menu.screen() == DesktopMenu.Screen.MAIN) {
			drawLine(g2d, frame, Line.plain(messages.get(helpKey())), top);
		}
	}

	/** Vrai quand l'écran du menu est ouvert sous cette entrée. */
	private boolean opens(DesktopMenu.Entry entry) {
		return switch (menu.screen()) {
		case ONLINE, ONLINE_STATUS -> entry == DesktopMenu.Entry.WEB_MULTIPLAYER;
		case SETTINGS -> entry == DesktopMenu.Entry.SETTINGS;
		case CREDITS -> entry == DesktopMenu.Entry.CREDITS;
		default -> false;
		};
	}

	/** Dessine la partie ouverte sous l'entrée, dont le bord haut est ici ; rend le bord bas de la partie. */
	private int drawOpenPart(Graphics2D g2d, ScreenFrame frame, DesktopMenu.Entry entry, int top) {
		return switch (entry) {
		case WEB_MULTIPLAYER -> drawOnlineForm(g2d, frame, top);
		case SETTINGS -> drawLinesFrom(g2d, frame, settingsLines(), top);
		default -> drawLinesFrom(g2d, frame, creditsLines(), top);
		};
	}

	private int drawOnlineForm(Graphics2D g2d, ScreenFrame frame, int top) {
		onlineForm.draw(g2d, frame, top);
		var bottom = top + OnlineForm.HEIGHT;
		return menu.screen() == DesktopMenu.Screen.ONLINE_STATUS ? drawLinesFrom(g2d, frame, statusLines(), bottom)
		        : bottom;
	}

	private String helpKey() {
		return preferences.isAtLeastOneXboxOneConnected() ? "f1OrViewForHelp" : "f1ForHelp";
	}

	/** Ce qu'une ligne est : une entrée dans son cadre, ou un texte seul. */
	private enum Kind {
		/** Un texte seul, blanc. */
		PLAIN,
		/** Un message d'échec, en rouge. */
		FAILURE,
		/** Le code de session, en jaune. */
		CODE,
		/** Une entrée qu'on peut choisir. */
		ENTRY,
		/** L'entrée choisie. */
		SELECTED_ENTRY,
		/** Une entrée qu'on ne peut pas choisir. */
		UNAVAILABLE_ENTRY;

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

	private Line entryLine(DesktopMenu.Entry entry) {
		return new Line(EntryLabels.of(messages, entry), kindOf(entry), () -> menu.hover(entry), () -> menu.click(entry));
	}

	private Kind kindOf(DesktopMenu.Entry entry) {
		if (!menu.isAvailable(entry)) {
			return Kind.UNAVAILABLE_ENTRY;
		}
		return entry == menu.selectedEntry() ? Kind.SELECTED_ENTRY : Kind.ENTRY;
	}

	private List<Line> settingsLines() {
		return Arrays.stream(DesktopMenu.Row.values()).map(row -> new Line(RowLabels.of(messages, menu.settings(), row),
		        row == menu.selectedRow() ? Kind.SELECTED_ENTRY : Kind.ENTRY, () -> menu.hover(row),
		        () -> menu.click(row))).toList();
	}

	private List<Line> creditsLines() {
		return CREDIT_KEYS.stream().map(key -> Line.plain(messages.get(key))).toList();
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

	/** Les lignes, l'une sous l'autre sous le titre, chacune dans la place d'un bouton. */
	private void drawLines(Graphics2D g2d, ScreenFrame frame, List<Line> lines) {
		drawLinesFrom(g2d, frame, lines, MenuLayout.firstBoxTop(frame));
	}

	/** Les lignes à partir de ce bord haut ; rend le bord bas de la dernière. */
	private int drawLinesFrom(Graphics2D g2d, ScreenFrame frame, List<Line> lines, int firstTop) {
		for (var i = 0; i < lines.size(); i++) {
			drawLine(g2d, frame, lines.get(i), MenuLayout.boxTopFrom(firstTop, i));
		}
		return MenuLayout.boxTopFrom(firstTop, lines.size());
	}

	private void drawLine(Graphics2D g2d, ScreenFrame frame, Line line, int boxTop) {
		switch (line.kind()) {
		case PLAIN -> drawText(g2d, frame, line, boxTop, Color.white);
		case FAILURE -> drawText(g2d, frame, line, boxTop, FAILURE);
		case CODE -> drawText(g2d, frame, line, boxTop, YELLOW);
		case ENTRY, SELECTED_ENTRY, UNAVAILABLE_ENTRY -> drawEntry(g2d, frame, line, boxTop);
		}
	}

	private void drawText(Graphics2D g2d, ScreenFrame frame, Line line, int boxTop, Color color) {
		text.line(g2d, frame, line.text(), MenuLayout.baselineIn(text.metrics(), boxTop), color);
	}

	/** Le cadre de l'entrée, puis, si on peut la choisir, la zone où la souris la reconnaît. */
	private void drawEntry(Graphics2D g2d, ScreenFrame frame, Line line, int boxTop) {
		entryBox.draw(g2d, frame, line.text(), boxTop, line.kind().boxState());
		if (line.kind() != Kind.UNAVAILABLE_ENTRY) {
			clickZones.add(EntryBox.boundsOf(frame, boxTop), line.onHover(), line.onClick());
		}
	}
}
