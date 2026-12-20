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
import java.awt.Image;
import java.awt.Stroke;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.controller.LocalRoom.RosterButton;
import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.tools.GameMainConstants;

/**
 * La salle du poste : le nombre de Ladybug, puis une ligne par appareil (le
 * personnage et ses commandes), l'organisateur en jaune, et ce qu'il reste à
 * faire. Elle dessine, {@link LocalRoom} décide.
 */
final class RoomScreen implements GameScreen {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final int ROW_SPACING = BLOCK * 5 / 4;
	/** Les lignes d'un appareil sont en plus petit, pour tenir dans 15 cases. */
	private static final float TEXT_SIZE = 24f;
	private static final Color ORGANIZER = Color.yellow;
	private static final int BUTTON_SIZE = BLOCK * 3 / 4;
	private static final int BUTTON_GAP = 8;
	private static final int SIGN_HALF = BUTTON_SIZE / 4;
	private static final Stroke BUTTON_LINE = new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

	private final LocalRoom room;
	private final CharacterViews characters;
	private final BodiesDrawing bodies;
	private final CenteredText text;
	private final ScreenMessages messages;

	RoomScreen(LocalRoom room, CharacterViews characters, BodiesDrawing bodies, CenteredText text,
	        ScreenMessages messages) {
		this.room = room;
		this.characters = characters;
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
			drawSeat(g2d, frame, seat, baseline);
			baseline += ROW_SPACING;
		}
		text.line(g2d, frame, messages.get(room.canLaunch() ? "room.launch" : "room.needLadybug"),
		        baseline + ROW_SPACING / 2, Color.white);
		text.line(g2d, frame, messages.get("room.join"), baseline + ROW_SPACING * 3 / 2, Color.white);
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

	private void drawSeat(Graphics2D g2d, ScreenFrame frame, LocalRoom.Seat seat, int baseline) {
		g2d.setFont(text.metrics().getFont().deriveFont(TEXT_SIZE));
		g2d.setColor(seat.organizer() ? ORGANIZER : Color.white);
		var character = seat.character();
		if (character != null) {
			var image = imageOf(character, frame);
			if (image != null) {
				g2d.drawImage(image, BLOCK, baseline - BLOCK + 4, BLOCK - 4, BLOCK - 4, null);
			}
		}
		g2d.drawString(character == null ? messages.get("room.watching") : label(character), BLOCK * 5 / 2, baseline);
		g2d.drawString(messages.get("room.device." + seat.device()), BLOCK * 9, baseline);
	}

	/** Le nom à la façon de la police du jeu : « Zorg » devient « zORG ». */
	private String label(String character) {
		if ("Ladybug".equals(character)) {
			return messages.get("room.ladybug");
		}
		return character.substring(0, 1).toLowerCase() + character.substring(1).toUpperCase();
	}

	/** Le fantôme ou le Ladybug, dans sa couleur. */
	private Image imageOf(String character, ScreenFrame frame) {
		return frame.snapshot().ghosts().stream().filter(ghost -> ghost.name().equals(character)).findFirst()
		        .map(ghost -> GhostsBodyImages.of(ghost.color()).getImage())
		        .orElseGet(() -> ladybugImage(character, frame));
	}

	private Image ladybugImage(String name, ScreenFrame frame) {
		var color = frame.snapshot().ladybugs().stream().filter(ladybug -> ladybug.name().equals(name)).findFirst()
		        .map(LadybugSnapshot::color).orElse(LadybugColor.BLUE);
		return characters.ladybug().getImage(GameMainConstants.POINT_RIGHT, color);
	}
}
