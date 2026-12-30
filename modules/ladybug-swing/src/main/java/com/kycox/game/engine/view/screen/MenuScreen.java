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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.preferences.LocalPreferences;

/** Le menu d'accueil, dessiné d'après l'état de {@link DesktopMenu} dans la {@link MenuColumn}. */
final class MenuScreen {
	private static final Color FAILURE = Color.red;
	private static final List<String> CREDIT_KEYS = List.of("credits.author", "credits.licence",
	        "credits.source.code", "credits.sounds");

	private final DesktopMenu menu;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final LocalPreferences preferences;
	private final MenuColumn column;
	private final EntryBox entryBox;
	private final ClickZones clickZones;
	private final OnlineForm onlineForm;
	private final ControlBox selectedRow;
	private final SoundButton soundButton;

	MenuScreen(DesktopMenu menu, CenteredText text, ScreenMessages messages, LocalPreferences preferences,
	        LadybugView ladybug, ClickZones clickZones, SoundButton soundButton) {
		this.soundButton = soundButton;
		this.clickZones = clickZones;
		this.menu = menu;
		this.text = text.withFont(MenuLayout.TEXT_FONT);
		this.messages = messages;
		this.preferences = preferences;
		this.column = new MenuColumn(this.text, ladybug);
		this.entryBox = new EntryBox(this.text);
		this.selectedRow = new ControlBox(this.text);
		this.onlineForm = new OnlineForm(menu, this.text, messages, clickZones);
	}

	/** Le haut-parleur, le titre, les entrées avec la partie ouverte sous la sienne, puis l’aide sur l’écran principal. */
	void draw(Graphics2D g2d, ScreenFrame frame) {
		soundButton.draw(g2d);
		column.drawTitle(g2d, frame);
		var below = column.drawEntries(g2d, frame, openSection(),
		        (entry, boxTop) -> drawLine(g2d, frame, entryLine(entry), boxTop));
		if (menu.screen() == DesktopMenu.Screen.MAIN) {
			drawLine(g2d, frame, Line.plain(messages.get(helpKey())), below);
		}
	}

	/** La partie que l'écran du menu ouvre, s'il en ouvre une. */
	private Optional<MenuColumn.OpenSection> openSection() {
		return switch (menu.screen()) {
		case ONLINE, ONLINE_STATUS -> section(DesktopMenu.Entry.WEB_MULTIPLAYER, this::drawOnlineForm);
		case SETTINGS -> section(DesktopMenu.Entry.SETTINGS,
		        (g2d, frame, top) -> drawFramedLines(g2d, frame, settingsLines(), top));
		case CREDITS -> section(DesktopMenu.Entry.CREDITS,
		        (g2d, frame, top) -> drawFramedLines(g2d, frame, creditsLines(), top));
		default -> Optional.empty();
		};
	}

	private static Optional<MenuColumn.OpenSection> section(DesktopMenu.Entry under, MenuColumn.OpenPart part) {
		return Optional.of(new MenuColumn.OpenSection(under, part));
	}

	private int drawOnlineForm(Graphics2D g2d, ScreenFrame frame, int top) {
		var status = menu.screen() == DesktopMenu.Screen.ONLINE_STATUS ? Optional.of(connectionStatus())
		        : Optional.<OnlineForm.Status>empty();
		return onlineForm.draw(g2d, frame, top, status);
	}

	private OnlineForm.Status connectionStatus() {
		var progress = menu.progress();
		return new OnlineForm.Status(messages.get("menu.online." + progress.name().toLowerCase(Locale.ROOT)),
		        progress.isFailure() ? FAILURE : Color.white);
	}

	/** Les lignes d'une partie ouverte, réunies dans un cadre ; rend le bord bas du cadre. */
	private int drawFramedLines(Graphics2D g2d, ScreenFrame frame, List<Line> lines, int top) {
		var box = new RoomFrame(frame, top, lines.size());
		box.draw(g2d);
		for (var i = 0; i < lines.size(); i++) {
			drawFramedLine(g2d, frame, lines.get(i), box.row(i));
		}
		return box.bottom();
	}

	/** La ligne choisie est remplie ; la souris reconnaît les lignes qu'on peut choisir. */
	private void drawFramedLine(Graphics2D g2d, ScreenFrame frame, Line line, Bounds row) {
		if (line.kind() == Kind.SELECTED_ENTRY) {
			selectedRow.draw(g2d, row, line.text(), ControlBox.State.FOCUSED);
		} else {
			text.line(g2d, frame, line.text(), MenuLayout.baselineIn(text.metrics(), row.y(), row.height()),
			        Color.white);
		}
		if (line.kind() != Kind.PLAIN) {
			clickZones.add(row, line.onHover(), line.onClick());
		}
	}

	private String helpKey() {
		return preferences.isAtLeastOneXboxOneConnected() ? "f1OrViewForHelp" : "f1ForHelp";
	}

	/** Ce qu'une ligne est : une entrée dans son cadre, ou un texte seul. */
	private enum Kind {
		/** Un texte seul, blanc. */
		PLAIN,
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

	private void drawLine(Graphics2D g2d, ScreenFrame frame, Line line, int boxTop) {
		switch (line.kind()) {
		case PLAIN -> drawText(g2d, frame, line, boxTop, Color.white);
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
