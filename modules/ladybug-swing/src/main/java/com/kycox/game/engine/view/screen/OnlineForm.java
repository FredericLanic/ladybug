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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.DesktopMenu.OnlineEntry;

/**
 * Les deux cadres qui s'ouvrent sous « Multijoueur », comme sur la page web : « Joueurs [2] [Créer] » et
 * « Code [____] [Rejoindre] ». Le bouton du cadre choisi est rempli de bleu, comme l'entrée choisie du menu.
 */
final class OnlineForm {
	private static final BasicStroke STROKE = new BasicStroke(2);
	private static final int ARC = 16;
	private static final int FRAME_HEIGHT = 56;
	/** D'un cadre au suivant : sa hauteur et 8 pixels de marge. */
	private static final int FRAME_PITCH = 64;
	/** La hauteur des deux cadres, « créer » et « rejoindre » : ce qui les suit se pose dessous. */
	static final int HEIGHT = 2 * FRAME_PITCH;
	private static final int CONTROL_HEIGHT = ControlBox.HEIGHT;
	private static final int GAP = 8;
	private static final int PLAYERS_WIDTH = 56;
	private static final int CODE_WIDTH = 72;
	private static final int BUTTON_PADDING = 20;
	private static final int ARROW_SIZE = 5;

	private final DesktopMenu menu;
	private final CenteredText labels;
	private final CenteredText controls;
	private final ControlBox controlBox;
	private final ScreenMessages messages;
	private final ClickZones clickZones;

	OnlineForm(DesktopMenu menu, CenteredText labels, ScreenMessages messages, ClickZones clickZones) {
		this.menu = menu;
		this.labels = labels;
		this.controls = labels.withFont(MenuLayout.CONTROL_FONT);
		this.controlBox = new ControlBox(controls);
		this.messages = messages;
		this.clickZones = clickZones;
	}

	/** @param top le bord haut du premier cadre */
	void draw(Graphics2D g2d, ScreenFrame frame, int top) {
		drawCreateFrame(g2d, frame, top);
		drawJoinFrame(g2d, frame, top + FRAME_PITCH);
	}

	private void drawCreateFrame(Graphics2D g2d, ScreenFrame frame, int top) {
		var label = messages.get("menu.online.players");
		var button = messages.get("menu.online.create");
		var row = new Row(frame, top, label, PLAYERS_WIDTH, button);
		row.drawFrameAndLabel(g2d);
		controlBox.draw(g2d, row.control(), Integer.toString(menu.onlinePlayers()), ControlBox.State.NORMAL);
		drawArrow(g2d, row.control());
		controlBox.draw(g2d, row.button(), button, stateOf(menu.selectedOnlineEntry() == OnlineEntry.CREATE));
		clickZones.add(row.control(), () -> menu.hover(OnlineEntry.CREATE), menu::clickPlayers);
		clickZones.add(row.button(), () -> menu.hover(OnlineEntry.CREATE), () -> menu.click(OnlineEntry.CREATE));
	}

	private void drawJoinFrame(Graphics2D g2d, ScreenFrame frame, int top) {
		var label = messages.get("menu.online.code.label");
		var button = messages.get("menu.online.join");
		var row = new Row(frame, top, label, CODE_WIDTH, button);
		var focused = menu.selectedOnlineEntry() == OnlineEntry.JOIN;
		row.drawFrameAndLabel(g2d);
		controlBox.draw(g2d, row.control(), menu.code().cells(), ControlBox.State.NORMAL);
		if (focused) {
			drawCursor(g2d, row.control());
		}
		controlBox.draw(g2d, row.button(), button, stateOf(focused));
		clickZones.add(row.control(), () -> menu.hover(OnlineEntry.JOIN), menu::clickCode);
		clickZones.add(row.button(), () -> menu.hover(OnlineEntry.JOIN), () -> menu.click(OnlineEntry.JOIN));
	}

	/** Où sont, dans un cadre, son nom, sa liste ou son champ, et son bouton : ils sont centrés ensemble. */
	private final class Row {
		private final Bounds frame;
		private final String label;
		private final int labelWidth;
		private final Bounds control;
		private final Bounds button;
		private final int baseline;

		Row(ScreenFrame screen, int top, String label, int controlWidth, String buttonLabel) {
			var buttonWidth = controls.metrics().stringWidth(buttonLabel) + BUTTON_PADDING;
			this.label = label;
			this.labelWidth = labels.metrics().stringWidth(label);
			var total = labelWidth + GAP + controlWidth + GAP + buttonWidth;
			var left = (screen.width() - MenuLayout.BOX_WIDTH) / 2;
			var controlTop = top + (FRAME_HEIGHT - CONTROL_HEIGHT) / 2;
			var start = left + (MenuLayout.BOX_WIDTH - total) / 2;
			this.frame = new Bounds(left, top, MenuLayout.BOX_WIDTH, FRAME_HEIGHT);
			this.control = new Bounds(start + labelWidth + GAP, controlTop, controlWidth, CONTROL_HEIGHT);
			this.button = new Bounds(control.x() + controlWidth + GAP, controlTop, buttonWidth, CONTROL_HEIGHT);
			this.baseline = MenuLayout.baselineIn(labels.metrics(), top + (FRAME_HEIGHT - MenuLayout.BOX_HEIGHT) / 2);
		}

		Bounds control() {
			return control;
		}

		Bounds button() {
			return button;
		}

		void drawFrameAndLabel(Graphics2D g2d) {
			SmoothEdges.draw(g2d, () -> {
				g2d.setStroke(STROKE);
				g2d.setColor(EntryBox.FRAME);
				g2d.drawRoundRect(frame.x(), frame.y(), frame.width(), frame.height(), ARC, ARC);
			});
			g2d.setFont(labels.metrics().getFont());
			g2d.setColor(Color.white);
			g2d.drawString(label, control.x() - GAP - labelWidth, baseline);
		}
	}

	private static ControlBox.State stateOf(boolean focused) {
		return focused ? ControlBox.State.FOCUSED : ControlBox.State.NORMAL;
	}

	/** Le triangle des listes, à droite du nombre. */
	private void drawArrow(Graphics2D g2d, Bounds list) {
		var x = list.x() + list.width() - 2 * ARROW_SIZE - 4;
		var y = list.y() + (CONTROL_HEIGHT - ARROW_SIZE) / 2;
		SmoothEdges.draw(g2d, () -> {
			g2d.setColor(Color.white);
			g2d.fillPolygon(new int[] { x, x + 2 * ARROW_SIZE, x + ARROW_SIZE }, new int[] { y, y, y + ARROW_SIZE }, 3);
		});
	}

	/** Un trait sous la case du code où va la prochaine lettre. */
	private void drawCursor(Graphics2D g2d, Bounds field) {
		var metrics = controls.metrics();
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
