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
import java.awt.Stroke;

import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.controller.LocalRoom.RosterButton;
import com.kycox.game.tools.GameMainConstants;

/**
 * La salle du poste : le nombre de Ladybug, puis une ligne par appareil (le
 * personnage et ses commandes), l'organisateur en jaune, et ce qu'il reste à
 * faire. Elle dessine, {@link LocalRoom} décide.
 */
final class RoomScreen implements GameScreen {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final int ROW_SPACING = BLOCK * 5 / 4;
	private static final int BUTTON_SIZE = BLOCK * 3 / 4;
	private static final int BUTTON_GAP = 8;
	private static final int SIGN_HALF = BUTTON_SIZE / 4;
	private static final Stroke BUTTON_LINE = new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

	private final LocalRoom room;
	private final SeatRowPainter seatPainter;
	private final BodiesDrawing bodies;
	private final CenteredText text;
	private final ScreenMessages messages;

	RoomScreen(LocalRoom room, CharacterViews characters, BodiesDrawing bodies, CenteredText text,
	        ScreenMessages messages) {
		this.room = room;
		this.seatPainter = new SeatRowPainter(characters, text, messages, SeatRowPainter::fromPhoto);
		this.bodies = bodies;
		this.text = text;
		this.messages = messages;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		bodies.drawGhosts(g2d, frame);
		var seats = room.seats();
		// titre, nombre de Ladybug, une ligne par appareil, puis deux lignes d'aide
		var top = frame.middleY() - (seats.size() + 5) * ROW_SPACING / 2;
		text.line(g2d, frame, messages.get("room.title"), top, Color.white);
		text.line(g2d, frame, messages.withRomanNumber("room.ladybugs", room.ladybugCount()), top + ROW_SPACING,
		        Color.white);
		var baseline = top + 3 * ROW_SPACING;
		// une lettre est posée sur sa ligne de base : son milieu est un peu plus haut
		drawRosterButtons(g2d, frame, baseline - BLOCK / 4 + Math.max(0, seats.size() - 1) * ROW_SPACING / 2);
		for (var seat : seats) {
			seatPainter.draw(g2d, frame, lineOf(seat), baseline);
			baseline += ROW_SPACING;
		}
		text.line(g2d, frame, messages.get(room.canLaunch() ? "room.launch" : "room.needLadybug"),
		        baseline + ROW_SPACING / 2, Color.white);
		text.line(g2d, frame, messages.get("room.join"), baseline + ROW_SPACING * 3 / 2, Color.white);
	}

	private SeatRowPainter.Line lineOf(LocalRoom.Seat seat) {
		return new SeatRowPainter.Line(seat.character(), messages.get("room.device." + seat.device()),
		        seat.organizer());
	}

	/** À droite de la liste : les boutons « + » au-dessus de « − », centrés sur elle. */
	private void drawRosterButtons(Graphics2D g2d, ScreenFrame frame, int listMiddle) {
		var x = frame.width() - 2 * BLOCK;
		drawRosterButton(g2d, RosterButton.ADD, x, listMiddle - BUTTON_SIZE - BUTTON_GAP / 2);
		drawRosterButton(g2d, RosterButton.REMOVE, x, listMiddle + BUTTON_GAP / 2);
	}

	private void drawRosterButton(Graphics2D g2d, RosterButton button, int x, int y) {
		var previous = g2d.getStroke();
		g2d.setColor(colorOf(button));
		g2d.setStroke(BUTTON_LINE);
		g2d.drawOval(x, y, BUTTON_SIZE, BUTTON_SIZE);
		var centerX = x + BUTTON_SIZE / 2;
		var centerY = y + BUTTON_SIZE / 2;
		g2d.drawLine(centerX - SIGN_HALF, centerY, centerX + SIGN_HALF, centerY);
		if (button == RosterButton.ADD) {
			g2d.drawLine(centerX, centerY - SIGN_HALF, centerX, centerY + SIGN_HALF);
		}
		g2d.setStroke(previous);
	}

	/** Les couleurs du menu : jaune pour l'action, gris quand elle est impossible. */
	private Color colorOf(RosterButton button) {
		if (room.isLit(button)) {
			return Color.yellow;
		}
		return room.isUseful(button) ? Color.white : Color.gray;
	}
}
