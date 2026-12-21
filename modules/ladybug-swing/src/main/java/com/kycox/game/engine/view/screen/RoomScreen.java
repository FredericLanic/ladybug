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

import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.controller.LocalRoom.RosterButton;
import com.kycox.game.menu.ClickZones.Bounds;

/**
 * La salle du poste, comme la colonne de la page web : un cadre avec le nombre de Ladybug, puis une ligne par appareil
 * (le personnage et ses commandes), l'organisateur en jaune, et ce qu'il reste à faire. Elle dessine,
 * {@link LocalRoom} décide.
 */
final class RoomScreen implements GameScreen {
	private static final int SIGN_WIDTH = RoomFrame.ROW_HEIGHT;
	private static final int COUNT_WIDTH = 40;
	private static final int GAP = 8;

	private final LocalRoom room;
	private final SeatRowPainter seatPainter;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final ControlBox controlBox;

	/** @param text écrit avec la police du menu */
	RoomScreen(LocalRoom room, CharacterViews characters, CenteredText text, ScreenMessages messages) {
		this.room = room;
		this.seatPainter = new SeatRowPainter(characters, text, messages, SeatRowPainter::fromPhoto);
		this.text = text;
		this.messages = messages;
		this.controlBox = new ControlBox(text.withFont(MenuLayout.CONTROL_FONT));
	}

	/** La salle est sur fond noir, comme la page web : pas de labyrinthe derrière elle. */
	@Override
	public boolean showsMaze() {
		return false;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		var seats = room.seats();
		var roomFrame = new RoomFrame(frame, MenuLayout.top(frame), 1 + seats.size());
		roomFrame.draw(g2d);
		drawLadybugCount(g2d, roomFrame.row(0));
		for (var i = 0; i < seats.size(); i++) {
			seatPainter.draw(g2d, frame, lineOf(seats.get(i)), roomFrame.row(1 + i));
		}
		drawFooter(g2d, frame, roomFrame.nextTop());
	}

	/** Le nom à gauche ; à droite, « − », le nombre, puis « + ». */
	private void drawLadybugCount(Graphics2D g2d, Bounds row) {
		var metrics = text.metrics();
		g2d.setFont(metrics.getFont());
		g2d.setColor(Color.white);
		g2d.drawString(messages.get("room.ladybugs"), row.x(), MenuLayout.baselineIn(metrics, row.y(), row.height()));
		var right = row.x() + row.width();
		var plus = new Bounds(right - SIGN_WIDTH, row.y(), SIGN_WIDTH, row.height());
		var count = new Bounds(plus.x() - GAP - COUNT_WIDTH, row.y(), COUNT_WIDTH, row.height());
		var minus = new Bounds(count.x() - GAP - SIGN_WIDTH, row.y(), SIGN_WIDTH, row.height());
		controlBox.draw(g2d, minus, "−", stateOf(RosterButton.REMOVE));
		controlBox.draw(g2d, count, Integer.toString(room.ladybugCount()), ControlBox.State.NORMAL);
		controlBox.draw(g2d, plus, "+", stateOf(RosterButton.ADD));
	}

	/** Rempli quand la touche est pressée, grisé quand elle ne sert à rien. */
	private ControlBox.State stateOf(RosterButton button) {
		if (room.isLit(button)) {
			return ControlBox.State.FOCUSED;
		}
		return room.isUseful(button) ? ControlBox.State.NORMAL : ControlBox.State.DISABLED;
	}

	private void drawFooter(Graphics2D g2d, ScreenFrame frame, int top) {
		var baseline = MenuLayout.baselineIn(text.metrics(), top, RoomFrame.ROW_HEIGHT);
		text.line(g2d, frame, messages.get(room.canLaunch() ? "room.launch" : "room.needLadybug"), baseline,
		        Color.white);
		text.line(g2d, frame, messages.get("room.join"), baseline + RoomFrame.ROW_HEIGHT, Color.white);
	}

	private SeatRowPainter.Line lineOf(LocalRoom.Seat seat) {
		return new SeatRowPainter.Line(seat.character(), messages.get("room.device." + seat.device()),
		        seat.organizer());
	}
}
