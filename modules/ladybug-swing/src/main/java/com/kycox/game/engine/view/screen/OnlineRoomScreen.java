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
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.OnlineRoom;
import com.kycox.game.engine.controller.RoomPicture;
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.menu.DesktopMenu;

/**
 * La salle d'une session du serveur, ouverte dans le menu sous « Multijoueur » : un cadre avec le code et le lien à
 * copier, le nombre de joueurs et de Ladybug, une ligne par joueur, puis ce qu'il reste à faire. Elle dessine ce que
 * {@link OnlineRoom} lui montre ; le serveur décide.
 */
final class OnlineRoomScreen implements GameScreen {
	private static final int CODE_SIZE = 20;
	private static final int LINK_SIZE = 12;
	/** Les lignes du nombre de joueurs et de Ladybug. */
	private static final int COUNT_ROWS = 2;
	/** Les lignes d'aide en bas du cadre. */
	private static final int FOOTER_ROWS = 2;

	private static final Map<RoomPicture.Refusal, String> REFUSAL_KEYS = Map.of(
	        RoomPicture.Refusal.CHARACTER_TAKEN, "room.online.refused.character",
	        RoomPicture.Refusal.PLAYER_COUNT, "room.online.refused.players",
	        RoomPicture.Refusal.LADYBUG_COUNT, "room.online.refused.ladybugs",
	        RoomPicture.Refusal.CANNOT_START, "room.online.refused.start",
	        RoomPicture.Refusal.OTHER, "room.online.refused");

	private final ClientMode mode;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final SeatRowPainter seatPainter;
	private final CopyRow copyRow;
	private final RoomMenu roomMenu;
	private final CountRow countRow;
	/** Les couleurs des Ladybug de la salle courante, lues par le dessin d'une ligne. */
	private Map<String, LadybugColor> ladybugColors = Map.of();

	/** @param text écrit avec la police du menu */
	OnlineRoomScreen(ClientMode mode, CharacterViews characters, CenteredText text, ScreenMessages messages,
	        CopyRow copyRow, RoomMenu roomMenu, CountRow countRow) {
		this.copyRow = copyRow;
		this.roomMenu = roomMenu;
		this.mode = mode;
		this.text = text;
		this.messages = messages;
		this.countRow = countRow;
		this.seatPainter = new SeatRowPainter(characters, text, messages,
		        (name, frame) -> Optional.ofNullable(ladybugColors.get(name)));
	}

	/** La salle est sur fond noir, comme la page web : pas de labyrinthe derrière elle. */
	@Override
	public boolean showsMaze() {
		return false;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		mode.onlineRoom().flatMap(OnlineRoom::picture).ifPresentOrElse(picture -> drawInMenu(g2d, frame, picture),
		        () -> text.oneLine(g2d, frame, messages.get("room.online.opening")));
	}

	private void drawInMenu(Graphics2D g2d, ScreenFrame frame, RoomPicture picture) {
		roomMenu.draw(g2d, frame, new MenuColumn.OpenSection(DesktopMenu.Entry.WEB_MULTIPLAYER,
		        (graphics, screen, top) -> drawRoom(graphics, screen, picture, top)));
	}

	private int drawRoom(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, int top) {
		ladybugColors = picture.ladybugColors();
		var invitationRows = picture.invitation().isEmpty() ? 1 : 2;
		var seats = picture.seats();
		var box = RoomFrame.tight(frame, top, invitationRows + COUNT_ROWS + seats.size() + FOOTER_ROWS);
		box.draw(g2d);
		drawInvitation(g2d, box, picture);
		countRow.draw(g2d, box.row(invitationRows), messages.get("room.players"), players(picture));
		countRow.draw(g2d, box.row(invitationRows + 1), messages.get("room.ladybugs"), ladybugs(picture));
		var firstSeat = invitationRows + COUNT_ROWS;
		for (var i = 0; i < seats.size(); i++) {
			seatPainter.draw(g2d, frame, lineOf(seats.get(i)), box.row(firstSeat + i));
		}
		drawFooter(g2d, frame, picture, box, firstSeat + seats.size());
		return box.bottom();
	}

	/** Le code et, si le serveur est connu, le lien d'invitation. */
	private void drawInvitation(Graphics2D g2d, RoomFrame box, RoomPicture picture) {
		copyRow.draw(g2d, box.row(0), messages.get("room.online.code"), picture.code(), CopyFeedback.Target.CODE,
		        CODE_SIZE);
		if (!picture.invitation().isEmpty()) {
			copyRow.draw(g2d, box.row(1), messages.get("room.online.invitation"), picture.invitation(),
			        CopyFeedback.Target.LINK, LINK_SIZE);
		}
	}

	/** On n'attend pas moins de joueurs qu'il n'y en a ; le serveur refuse un nombre trop grand. */
	private Counter players(RoomPicture picture) {
		var expected = picture.expectedPlayers();
		var fewest = Math.max(1, picture.seats().size());
		return new Counter(expected,
		        ownersSign(expected > fewest, OnlineRoom::removeLastPlayer),
		        ownersSign(true, OnlineRoom::addKeyboardPlayer));
	}

	private Counter ladybugs(RoomPicture picture) {
		var count = picture.ladybugCount();
		return new Counter(count, ownersSign(count > 1, room -> room.changeLadybugCount(-1)),
		        ownersSign(count < DesktopMenu.MAX_ONLINE_LADYBUGS, room -> room.changeLadybugCount(1)));
	}

	/** Un signe que seul l'organisateur peut cliquer, et seulement s'il peut servir. */
	private Optional<Runnable> ownersSign(boolean useful, Consumer<OnlineRoom> change) {
		return mode.onlineRoom().filter(room -> useful && room.canChangeSettings())
		        .map(room -> () -> change.accept(room));
	}

	private SeatRowPainter.Line lineOf(RoomPicture.Seat seat) {
		var tags = Stream.of(seat.mine() ? messages.get("room.online.you") : "",
		        seat.ready() ? messages.get("room.online.seat.ready") : "").filter(tag -> !tag.isEmpty());
		return new SeatRowPainter.Line(seat.character(), tags.collect(Collectors.joining(" ")), seat.organizer());
	}

	/** Le décompte s'il court, sinon ce qu'il reste à faire ; un refus du serveur passe avant l'aide. */
	private void drawFooter(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, RoomFrame box, int firstRow) {
		var next = baselineOf(box.row(firstRow));
		if (picture.countdown() > 0) {
			text.line(g2d, frame, messages.withNumber("room.online.countdown", picture.countdown()), next,
			        Color.yellow);
		} else if (picture.refusal().isPresent()) {
			text.line(g2d, frame, messages.get(REFUSAL_KEYS.get(picture.refusal().get())), next, Color.red);
		} else {
			text.line(g2d, frame, messages.get(nextStepKey(picture)), next, Color.white);
		}
		text.line(g2d, frame, messages.get(isReady(picture) ? "room.online.change" : "room.online.help"),
		        baselineOf(box.row(firstRow + 1)), Color.white);
	}

	private int baselineOf(Bounds row) {
		return MenuLayout.baselineIn(text.metrics(), row.y(), row.height());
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
