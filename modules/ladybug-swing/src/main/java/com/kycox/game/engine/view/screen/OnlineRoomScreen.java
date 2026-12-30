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

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.OnlineRoom;
import com.kycox.game.engine.controller.RoomPicture;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.menu.DesktopMenu;

/**
 * La salle d'une session du serveur, ouverte dans le menu sous « Multijoueur » : un premier cadre avec le code et le
 * lien à copier ; un second avec le nombre de joueurs et de Ladybug, une ligne par joueur, puis ce qu'il reste à faire.
 * Elle dessine ce que {@link OnlineRoom} lui montre ; le serveur décide.
 */
final class OnlineRoomScreen implements GameScreen {
	private static final int CODE_SIZE = 20;
	private static final int LINK_SIZE = 12;
	/** Les lignes du nombre de joueurs et de Ladybug. */
	private static final int COUNT_ROWS = 2;
	private static final int ICON_SIZE = 20;
	private static final int ICON_GAP = 4;
	private static final int CHARACTER_WIDTH = 108;
	private static final int READY_WIDTH = 90;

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
	private final Selector selector;
	private final ControlBox button;
	private final ClickZones clickZones;
	/** Les couleurs des Ladybug de la salle courante, lues par le dessin d'une ligne. */
	private Map<String, LadybugColor> ladybugColors = Map.of();

	/** @param text écrit avec la police du menu */
	OnlineRoomScreen(ClientMode mode, CharacterViews characters, CenteredText text, ScreenMessages messages,
	        CopyRow copyRow, RoomMenu roomMenu, ClickZones clickZones) {
		this.copyRow = copyRow;
		this.roomMenu = roomMenu;
		this.mode = mode;
		this.text = text;
		this.messages = messages;
		this.countRow = new CountRow(text, clickZones);
		this.selector = new Selector(text.withFont(MenuLayout.CONTROL_FONT), clickZones);
		this.button = new ControlBox(text);
		this.clickZones = clickZones;
		this.seatPainter = new SeatRowPainter(characters, text, messages,
		        (name, frame) -> Optional.ofNullable(ladybugColors.get(name)));
	}

	/** La salle est sur fond noir, comme la page web : pas de labyrinthe derrière elle. */
	@Override
	public boolean showsMaze() {
		return false;
	}

	/** La poursuite n'apparaît qu'avec le menu, une fois la salle reçue du serveur. */
	@Override
	public boolean showsChase() {
		return mode.onlineRoom().flatMap(OnlineRoom::picture).isPresent();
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
		var invitationBottom = drawInvitation(g2d, frame, picture, top);
		return drawPreparation(g2d, frame, picture, invitationBottom + MenuLayout.SECTION_GAP);
	}

	/** La partie qui se prépare : les nombres, les joueurs, puis ce qu'il reste à faire. */
	private int drawPreparation(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, int top) {
		ladybugColors = picture.ladybugColors();
		var seats = picture.seats();
		var status = statusOf(picture);
		var organizer = picture.mySeat().map(RoomPicture.Seat::organizer).orElse(false);
		var box = RoomFrame.tight(frame, top,
		        COUNT_ROWS + seats.size() + (status.isPresent() ? 1 : 0) + (organizer ? 1 : 0));
		box.draw(g2d);
		countRow.draw(g2d, box.row(0), messages.get("room.players"), players(picture));
		countRow.draw(g2d, box.row(1), messages.get("room.ladybugs"), ladybugs(picture));
		var row = COUNT_ROWS;
		for (var seat : seats) {
			drawSeat(g2d, frame, picture, seat, box.row(row++));
		}
		if (status.isPresent()) {
			drawStatus(g2d, frame, status.get(), box.row(row++));
		}
		if (organizer) {
			drawPlayButton(g2d, picture, box.row(row));
		}
		return box.bottom();
	}

	/** La ligne de ce poste se change avec les chevrons et le bouton « Prêt » ; celles des autres se lisent. */
	private void drawSeat(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, RoomPicture.Seat seat,
	        Bounds row) {
		if (seat.mine()) {
			drawMySeat(g2d, frame, seat, row);
			drawReadyButton(g2d, picture, seat, row);
		} else {
			seatPainter.draw(g2d, frame, lineOf(seat), row);
		}
	}

	private void drawMySeat(Graphics2D g2d, ScreenFrame frame, RoomPicture.Seat seat, Bounds row) {
		seatPainter.imageOf(seat.character(), frame).ifPresent(image -> g2d.drawImage(image, row.x(),
		        row.y() + (row.height() - ICON_SIZE) / 2, ICON_SIZE, ICON_SIZE, null));
		selector.draw(g2d, new Bounds(row.x() + ICON_SIZE + ICON_GAP, row.y(), CHARACTER_WIDTH, row.height()),
		        seatPainter.nameOf(seat.character()), () -> withRoom(room -> room.selectCharacter(-1)),
		        () -> withRoom(room -> room.selectCharacter(1)));
	}

	/** À droite de la ligne, pour qui tient un personnage : entouré, puis rempli une fois prêt. */
	private void drawReadyButton(Graphics2D g2d, RoomPicture picture, RoomPicture.Seat seat, Bounds row) {
		if (seat.character() == null) {
			return;
		}
		var bounds = new Bounds(row.x() + row.width() - READY_WIDTH, row.y(), READY_WIDTH, row.height());
		var click = roomRequest(picture.countdown() == 0, OnlineRoom::toggleReady);
		drawButton(g2d, bounds, "room.online.button.ready", readyState(seat, click), click);
	}

	private static ControlBox.State readyState(RoomPicture.Seat seat, Optional<Runnable> click) {
		if (click.isEmpty()) {
			return ControlBox.State.DISABLED;
		}
		return seat.ready() ? ControlBox.State.FOCUSED : ControlBox.State.NORMAL;
	}

	private void withRoom(Consumer<OnlineRoom> request) {
		mode.onlineRoom().ifPresent(request);
	}

	/** Le code et, si le serveur est connu, le lien d'invitation ; rend le bord bas de leur cadre. */
	private int drawInvitation(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, int top) {
		var hasLink = !picture.invitation().isEmpty();
		var box = RoomFrame.tight(frame, top, hasLink ? 2 : 1);
		box.draw(g2d);
		copyRow.draw(g2d, box.row(0), messages.get("room.online.code"), picture.code(), CopyFeedback.Target.CODE,
		        CODE_SIZE);
		if (hasLink) {
			copyRow.draw(g2d, box.row(1), messages.get("room.online.invitation"), picture.invitation(),
			        CopyFeedback.Target.LINK, LINK_SIZE);
		}
		return box.bottom();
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
		var readiness = messages.get(seat.ready() ? "room.online.seat.ready" : "room.online.seat.waiting");
		return new SeatRowPainter.Line(seat.character(), readiness, seat.organizer());
	}

	/** Ce que la ligne d'état dit : le décompte, un refus du serveur, ou ce qu'on attend de la personne. */
	private record Status(String message, Color color) {
	}

	private Optional<Status> statusOf(RoomPicture picture) {
		if (picture.countdown() > 0) {
			return Optional.of(new Status(messages.withNumber("room.online.countdown", picture.countdown()),
			        Color.yellow));
		}
		if (picture.refusal().isPresent()) {
			return Optional.of(new Status(messages.get(REFUSAL_KEYS.get(picture.refusal().get())), Color.red));
		}
		return waitingKey(picture).map(key -> new Status(messages.get(key), Color.white));
	}

	/** Rien à dire à qui peut lancer ou doit encore se déclarer prêt : un bouton le montre. */
	private static Optional<String> waitingKey(RoomPicture picture) {
		var mine = picture.mySeat();
		if (mine.isEmpty() || mine.get().character() == null) {
			return Optional.of("room.online.choose");
		}
		return mine.get().ready() && !picture.canLaunch() ? Optional.of("room.online.waiting") : Optional.empty();
	}

	private void drawStatus(Graphics2D g2d, ScreenFrame frame, Status status, Bounds row) {
		text.line(g2d, frame, status.message(), baselineOf(row), status.color());
	}

	private Optional<Runnable> roomRequest(boolean possible, Consumer<OnlineRoom> request) {
		return mode.onlineRoom().filter(room -> possible).map(room -> () -> request.accept(room));
	}

	/** « Jouer », que seul l'organisateur voit ; grisé tant que la partie ne peut pas partir. */
	private void drawPlayButton(Graphics2D g2d, RoomPicture picture, Bounds row) {
		var click = roomRequest(picture.canLaunch(), OnlineRoom::launch);
		var state = click.isPresent() ? ControlBox.State.FOCUSED : ControlBox.State.DISABLED;
		drawButton(g2d, row, "room.play", state, click);
	}

	private void drawButton(Graphics2D g2d, Bounds bounds, String labelKey, ControlBox.State state,
	        Optional<Runnable> onClick) {
		button.draw(g2d, bounds, messages.get(labelKey), state);
		onClick.ifPresent(click -> clickZones.add(bounds, ClickZones.NO_ACTION, click));
	}

	private int baselineOf(Bounds row) {
		return MenuLayout.baselineIn(text.metrics(), row.y(), row.height());
	}
}
