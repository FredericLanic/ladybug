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
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.OnlineRoom;
import com.kycox.game.engine.controller.RoomPicture;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.tools.GameMainConstants;

/**
 * La salle d'une session du serveur : le code à donner aux invités, le nombre de Ladybug et de
 * joueurs, une ligne par joueur et ce qu'il reste à faire. Elle dessine ce que
 * {@link OnlineRoom} lui montre ; le serveur décide.
 */
final class OnlineRoomScreen implements GameScreen {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final int ROW_SPACING = BLOCK * 5 / 4;
	/** La page se mesure en demi-lignes : titre, code et lien à copier, joueurs, Ladybug, les sièges, le pied et l'aide. */
	private static final int TITLE_ROW = 0;
	private static final int CODE_LABEL_ROW = 2;
	private static final int CODE_VALUE_ROW = 4;
	private static final int LINK_LABEL_ROW = 6;
	private static final int LINK_VALUE_ROW = 8;
	private static final int PLAYERS_ROW = 11;
	private static final int LADYBUGS_ROW = 13;
	private static final int FIRST_SEAT_ROW = 16;
	/** Les demi-lignes autour des sièges : celles d'avant (jusqu'au premier siège) et le pied avec l'aide. */
	private static final int FIXED_HALF_ROWS = FIRST_SEAT_ROW + 3;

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
	private final CopyRow copyRow;
	/** Les couleurs des Ladybug de la salle courante, lues par le dessin d'une ligne. */
	private Map<String, LadybugColor> ladybugColors = Map.of();

	OnlineRoomScreen(ClientMode mode, CharacterViews characters, BodiesDrawing bodies, CenteredText text,
	        ScreenMessages messages, CopyRow copyRow) {
		this.copyRow = copyRow;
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
		var top = frame.middleY() - (picture.seats().size() * 2 + FIXED_HALF_ROWS) * ROW_SPACING / 4;
		text.line(g2d, frame, messages.get("room.online.title"), rowAt(top, TITLE_ROW), Color.white);
		// le code et le lien portent des chiffres : la police du jeu n'en a pas
		copyRow.draw(g2d, frame, messages.get("room.online.code"), picture.code(), CopyFeedback.Target.CODE,
		        rowAt(top, CODE_LABEL_ROW), rowAt(top, CODE_VALUE_ROW));
		if (!picture.invitation().isEmpty()) {
			copyRow.draw(g2d, frame, messages.get("room.online.invitation"), picture.invitation(),
			        CopyFeedback.Target.LINK, rowAt(top, LINK_LABEL_ROW), rowAt(top, LINK_VALUE_ROW));
		}
		text.line(g2d, frame, messages.withRomanNumber("room.online.players", picture.expectedPlayers()),
		        rowAt(top, PLAYERS_ROW), Color.white);
		text.line(g2d, frame, messages.withRomanNumber("room.ladybugs", picture.ladybugCount()),
		        rowAt(top, LADYBUGS_ROW), Color.white);
		var baseline = rowAt(top, FIRST_SEAT_ROW);
		for (var seat : picture.seats()) {
			seatPainter.draw(g2d, frame, lineOf(seat), baseline);
			baseline += ROW_SPACING;
		}
		drawFooter(g2d, frame, picture, baseline + ROW_SPACING / 2);
	}

	/** La ligne de base de la demi-ligne {@code halfRows}, comptée depuis le haut de la page. */
	private static int rowAt(int top, int halfRows) {
		return top + ROW_SPACING * halfRows / 2;
	}

	private SeatRowPainter.Line lineOf(RoomPicture.Seat seat) {
		var tags = Stream.of(seat.mine() ? messages.get("room.online.you") : "",
		        seat.ready() ? messages.get("room.online.seat.ready") : "").filter(tag -> !tag.isEmpty());
		return new SeatRowPainter.Line(seat.character(), tags.collect(Collectors.joining(" ")), seat.organizer());
	}

	/** Le décompte s'il court, sinon ce qu'il reste à faire ; un refus du serveur passe avant l'aide. */
	private void drawFooter(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, int baseline) {
		if (picture.countdown() > 0) {
			text.line(g2d, frame, messages.withRomanNumber("room.online.countdown", picture.countdown()), baseline,
			        Color.yellow);
		} else if (picture.refusal().isPresent()) {
			text.line(g2d, frame, messages.get(REFUSAL_KEYS.get(picture.refusal().get())), baseline, Color.red);
		} else {
			text.line(g2d, frame, messages.get(nextStepKey(picture)), baseline, Color.white);
		}
		text.line(g2d, frame, messages.get(isReady(picture) ? "room.online.change" : "room.online.help"),
		        baseline + ROW_SPACING, Color.white);
	}

	/** Ce que ce poste a à faire : lancer, choisir un personnage, se déclarer prêt, ou attendre le départ. */
	private static String nextStepKey(RoomPicture picture) {
		if (picture.canLaunch()) {
			return "room.launch";
		}
		var mine = picture.mySeat();
		if (mine.isEmpty() || mine.get().character() == null) {
			return "room.online.choose";
		}
		return mine.get().ready() ? "room.online.waiting" : "room.online.ready";
	}

	private static boolean isReady(RoomPicture picture) {
		return picture.mySeat().map(RoomPicture.Seat::ready).orElse(false);
	}
}
