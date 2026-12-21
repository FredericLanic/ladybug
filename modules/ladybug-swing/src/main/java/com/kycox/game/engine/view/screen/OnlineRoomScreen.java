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
import java.util.Map;
import java.util.Optional;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.OnlineRoom;
import com.kycox.game.engine.controller.RoomPicture;
import com.kycox.game.tools.GameMainConstants;

/**
 * La salle d'une session du serveur : le code à donner aux invités, le nombre de Ladybug et de
 * joueurs, une ligne par joueur et ce qu'il reste à faire. Elle dessine ce que
 * {@link OnlineRoom} lui montre ; le serveur décide.
 */
final class OnlineRoomScreen implements GameScreen {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final int ROW_SPACING = BLOCK * 5 / 4;
	/** Les lignes fixes : titre, code, joueurs, Ladybug, puis deux d'aide et le refus ou le décompte. */
	private static final int FIXED_ROWS = 8;

	private static final Map<RoomPicture.Refusal, String> REFUSAL_KEYS = Map.of(
	        RoomPicture.Refusal.CHARACTER_TAKEN, "room.online.refused.character",
	        RoomPicture.Refusal.PLAYER_COUNT, "room.online.refused.players",
	        RoomPicture.Refusal.LADYBUG_COUNT, "room.online.refused.ladybugs",
	        RoomPicture.Refusal.CANNOT_START, "room.online.refused.start",
	        RoomPicture.Refusal.OTHER, "room.online.refused");

	private final ClientMode mode;
	private final BodiesDrawing bodies;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final SeatRowPainter seatPainter;
	/** Les couleurs des Ladybug de la salle courante, lues par le dessin d'une ligne. */
	private Map<String, LadybugColor> ladybugColors = Map.of();

	OnlineRoomScreen(ClientMode mode, CharacterViews characters, BodiesDrawing bodies, CenteredText text,
	        ScreenMessages messages) {
		this.mode = mode;
		this.bodies = bodies;
		this.text = text;
		this.messages = messages;
		this.seatPainter = new SeatRowPainter(characters, text, messages,
		        (name, frame) -> Optional.ofNullable(ladybugColors.get(name)));
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		bodies.drawGhosts(g2d, frame);
		mode.onlineRoom().flatMap(OnlineRoom::picture).ifPresentOrElse(picture -> draw(g2d, frame, picture),
		        () -> text.oneLine(g2d, frame, messages.get("room.online.opening")));
	}

	private void draw(Graphics2D g2d, ScreenFrame frame, RoomPicture picture) {
		ladybugColors = picture.ladybugColors();
		var top = frame.middleY() - (picture.seats().size() + FIXED_ROWS) * ROW_SPACING / 2;
		text.line(g2d, frame, messages.get("room.online.title"), top, Color.white);
		// le code porte des chiffres : la police du jeu n'en a pas
		text.systemLine(g2d, frame, picture.code(), top + ROW_SPACING, Color.yellow);
		text.line(g2d, frame, messages.get("room.online.code"), top + ROW_SPACING * 3 / 2, Color.white);
		text.line(g2d, frame, messages.withRomanNumber("room.online.players", picture.expectedPlayers()),
		        top + ROW_SPACING * 5 / 2, Color.white);
		text.line(g2d, frame, messages.withRomanNumber("room.ladybugs", picture.ladybugCount()),
		        top + ROW_SPACING * 7 / 2, Color.white);
		var baseline = top + 5 * ROW_SPACING;
		for (var seat : picture.seats()) {
			seatPainter.draw(g2d, frame, lineOf(seat), baseline);
			baseline += ROW_SPACING;
		}
		drawFooter(g2d, frame, picture, baseline + ROW_SPACING / 2);
	}

	private SeatRowPainter.Line lineOf(RoomPicture.Seat seat) {
		return new SeatRowPainter.Line(seat.character(), seat.mine() ? messages.get("room.online.you") : "",
		        seat.organizer());
	}

	/** Le décompte s'il court, sinon ce qu'il reste à faire ; un refus du serveur passe avant l'aide. */
	private void drawFooter(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, int baseline) {
		if (picture.countdown() > 0) {
			text.line(g2d, frame, messages.withRomanNumber("room.online.countdown", picture.countdown()), baseline,
			        Color.yellow);
		} else if (picture.refusal().isPresent()) {
			text.line(g2d, frame, messages.get(REFUSAL_KEYS.get(picture.refusal().get())), baseline, Color.red);
		} else {
			text.line(g2d, frame, messages.get(picture.canLaunch() ? "room.launch" : "room.online.waiting"), baseline,
			        Color.white);
		}
		text.line(g2d, frame, messages.get("room.online.help"), baseline + ROW_SPACING, Color.white);
	}
}
