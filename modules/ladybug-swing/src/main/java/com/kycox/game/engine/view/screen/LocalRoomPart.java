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
import com.kycox.game.menu.ClickZones.Bounds;

/**
 * La salle du poste, telle qu'elle s'ouvre sous son entrée du menu : un cadre avec le nombre de joueurs et de Ladybug,
 * une ligne par appareil (le personnage et ses commandes), l'organisateur en jaune, et ce qu'il reste à faire.
 * Elle dessine, {@link LocalRoom} décide.
 */
final class LocalRoomPart implements MenuColumn.OpenPart {
	/** Les lignes du nombre de joueurs et de Ladybug. */
	private static final int COUNT_ROWS = 2;
	/** Les lignes d'aide en bas du cadre. */
	private static final int FOOTER_ROWS = 2;

	private final LocalRoom room;
	private final SeatRowPainter seatPainter;
	private final CountRow countRow;
	private final CenteredText text;
	private final ScreenMessages messages;

	/** @param text écrit avec la police du menu */
	LocalRoomPart(LocalRoom room, CharacterViews characters, CenteredText text, ScreenMessages messages,
	        CountRow countRow) {
		this.room = room;
		this.seatPainter = new SeatRowPainter(characters, text, messages, SeatRowPainter::fromPhoto);
		this.countRow = countRow;
		this.text = text;
		this.messages = messages;
	}

	@Override
	public int draw(Graphics2D g2d, ScreenFrame frame, int top) {
		var seats = room.seats();
		var box = RoomFrame.tight(frame, top, COUNT_ROWS + seats.size() + FOOTER_ROWS);
		box.draw(g2d);
		countRow.draw(g2d, box.row(0), messages.get("room.players"), players(seats.size()));
		countRow.draw(g2d, box.row(1), messages.get("room.ladybugs"), ladybugs());
		for (var i = 0; i < seats.size(); i++) {
			seatPainter.draw(g2d, frame, lineOf(seats.get(i)), box.row(COUNT_ROWS + i));
		}
		var help = COUNT_ROWS + seats.size();
		drawHelp(g2d, frame, box.row(help), room.canLaunch() ? "room.launch" : "room.needLadybug");
		drawHelp(g2d, frame, box.row(help + 1), "room.join");
		return box.bottom();
	}

	private Counter players(int seated) {
		return new Counter(seated, Counter.when(room.canRemovePlayer(), room::removeLastPlayer),
		        Counter.when(room.canAddPlayer(), room::addKeyboardPlayer));
	}

	private Counter ladybugs() {
		return new Counter(room.ladybugCount(),
		        Counter.when(room.canRemoveLadybug(), () -> room.changeLadybugCount(-1)),
		        Counter.when(room.canAddLadybug(), () -> room.changeLadybugCount(1)));
	}

	private void drawHelp(Graphics2D g2d, ScreenFrame frame, Bounds row, String key) {
		text.line(g2d, frame, messages.get(key), MenuLayout.baselineIn(text.metrics(), row.y(), row.height()),
		        Color.white);
	}

	private SeatRowPainter.Line lineOf(LocalRoom.Seat seat) {
		return new SeatRowPainter.Line(seat.character(), messages.get("room.device." + seat.device()),
		        seat.organizer());
	}
}
