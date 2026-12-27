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
import java.util.Optional;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.DesktopMenu.OnlineEntry;

/**
 * Le cadre qui s'ouvre sous « Multijoueur » : les nombres de joueurs et de Ladybug, « Code [____] [Rejoindre] », puis
 * « Créer », « Jouer » et, pendant la connexion, où elle en est. Le bouton choisi est rempli de bleu ;
 * « Rejoindre » reste grisé tant que le code est incomplet, et « Jouer » tant qu'il n'y a pas de salle.
 */
final class OnlineForm {
	/** Les lignes du cadre, sans l'état de la connexion. */
	private static final int FORM_ROWS = 5;
	private static final int PLAYERS_ROW = 0;
	private static final int LADYBUGS_ROW = 1;
	private static final int JOIN_ROW = 2;
	private static final int CREATE_ROW = 3;
	private static final int PLAY_ROW = 4;
	private static final int GAP = 8;
	private static final int CODE_WIDTH = 72;
	private static final int BUTTON_WIDTH = 100;

	/** La ligne qui dit où en est la connexion. */
	record Status(String message, Color color) {
	}

	private final DesktopMenu menu;
	private final CenteredText labels;
	private final ControlBox controlBox;
	private final CountRow countRow;
	private final ScreenMessages messages;
	private final ClickZones clickZones;

	OnlineForm(DesktopMenu menu, CenteredText labels, ScreenMessages messages, ClickZones clickZones) {
		this.menu = menu;
		this.labels = labels;
		this.controlBox = new ControlBox(labels.withFont(MenuLayout.CONTROL_FONT));
		this.countRow = new CountRow(labels, clickZones);
		this.messages = messages;
		this.clickZones = clickZones;
	}

	/**
	 * @param top le bord haut du cadre
	 * @return son bord bas
	 */
	int draw(Graphics2D g2d, ScreenFrame frame, int top, Optional<Status> status) {
		var box = new RoomFrame(frame, top, FORM_ROWS + (status.isPresent() ? 1 : 0));
		box.draw(g2d);
		countRow.draw(g2d, box.row(PLAYERS_ROW), messages.get("room.players"), players());
		countRow.draw(g2d, box.row(LADYBUGS_ROW), messages.get("room.ladybugs"), ladybugs());
		drawJoin(g2d, box.row(JOIN_ROW));
		drawCreate(g2d, box.row(CREATE_ROW));
		drawPlay(g2d, box.row(PLAY_ROW));
		status.ifPresent(line -> drawStatus(g2d, frame, box.row(FORM_ROWS), line));
		return box.bottom();
	}

	private Counter players() {
		var count = menu.onlinePlayers();
		return new Counter(count, sign(count > 1, () -> menu.clickPlayers(-1)),
		        sign(count < DesktopMenu.MAX_ONLINE_PLAYERS, () -> menu.clickPlayers(1)));
	}

	private Counter ladybugs() {
		var count = menu.onlineLadybugs();
		return new Counter(count, sign(count > 1, () -> menu.clickLadybugs(-1)),
		        sign(count < DesktopMenu.MAX_ONLINE_LADYBUGS, () -> menu.clickLadybugs(1)));
	}

	/** Pendant la connexion, les nombres sont déjà partis : plus aucun signe ne sert. */
	private Optional<Runnable> sign(boolean useful, Runnable action) {
		return Counter.when(useful && menu.screen() == DesktopMenu.Screen.ONLINE, action);
	}

	private void drawJoin(Graphics2D g2d, Bounds row) {
		var metrics = labels.metrics();
		g2d.setFont(metrics.getFont());
		g2d.setColor(Color.white);
		g2d.drawString(messages.get("menu.online.code.label"), row.x(),
		        MenuLayout.baselineIn(metrics, row.y(), row.height()));
		var button = joinButtonIn(row);
		var code = new Bounds(button.x() - GAP - CODE_WIDTH, row.y(), CODE_WIDTH, row.height());
		var focused = menu.selectedOnlineEntry() == OnlineEntry.JOIN;
		controlBox.draw(g2d, code, menu.code().cells(), ControlBox.State.NORMAL);
		if (focused) {
			drawCursor(g2d, code);
		}
		var complete = menu.code().isComplete();
		controlBox.draw(g2d, button, messages.get("menu.online.join"),
		        complete ? stateOf(focused) : ControlBox.State.DISABLED);
		clickZones.add(code, () -> menu.hover(OnlineEntry.JOIN), menu::clickCode);
		if (complete) {
			clickZones.add(button, () -> menu.hover(OnlineEntry.JOIN), () -> menu.click(OnlineEntry.JOIN));
		}
	}

	private void drawCreate(Graphics2D g2d, Bounds row) {
		controlBox.draw(g2d, row, messages.get("menu.online.create"),
		        stateOf(menu.selectedOnlineEntry() == OnlineEntry.CREATE));
		clickZones.add(row, () -> menu.hover(OnlineEntry.CREATE), () -> menu.click(OnlineEntry.CREATE));
	}

	/** La partie se lance depuis la salle : d'ici là, le bouton est montré sans pouvoir servir. */
	private void drawPlay(Graphics2D g2d, Bounds row) {
		controlBox.draw(g2d, row, messages.get("room.play"), ControlBox.State.DISABLED);
	}

	/** « Rejoindre » est à droite, à côté du code. */
	private static Bounds joinButtonIn(Bounds row) {
		return new Bounds(row.x() + row.width() - BUTTON_WIDTH, row.y(), BUTTON_WIDTH, row.height());
	}

	private void drawStatus(Graphics2D g2d, ScreenFrame frame, Bounds row, Status status) {
		labels.line(g2d, frame, status.message(), MenuLayout.baselineIn(labels.metrics(), row.y(), row.height()),
		        status.color());
	}

	private static ControlBox.State stateOf(boolean focused) {
		return focused ? ControlBox.State.FOCUSED : ControlBox.State.NORMAL;
	}

	/** Un trait jaune sous la case du code où l’on écrit. */
	private void drawCursor(Graphics2D g2d, Bounds field) {
		var metrics = controlBox.metrics();
		var cells = menu.code().cells();
		var cursor = menu.code().cursor();
		var textLeft = field.x() + (field.width() - metrics.stringWidth(cells)) / 2;
		var from = textLeft + metrics.stringWidth(cells.substring(0, cursor));
		var to = from + metrics.charWidth(cells.charAt(cursor));
		var y = field.y() + field.height() - 6;
		g2d.setColor(Color.yellow);
		g2d.drawLine(from, y, to, y);
	}
}
