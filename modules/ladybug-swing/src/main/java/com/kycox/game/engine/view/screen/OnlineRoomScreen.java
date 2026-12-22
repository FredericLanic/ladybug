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
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.menu.CopyFeedback;

/**
 * La salle d'une session du serveur, comme la colonne de la page web : un cadre pour le code et le lien à copier, un
 * cadre pour le nombre de joueurs et de Ladybug et une ligne par joueur, puis ce qu'il reste à faire. Elle dessine
 * ce que {@link OnlineRoom} lui montre ; le serveur décide.
 */
final class OnlineRoomScreen implements GameScreen {
	private static final int CODE_SIZE = 20;
	private static final int LINK_SIZE = 12;
	/** Le nombre de joueurs et de Ladybug est dans une petite zone à droite de son nom. */
	private static final int COUNT_WIDTH = 56;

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
	private final RoomSettingsMenu settingsMenu;
	private final ControlBox countBox;
	/** Les couleurs des Ladybug de la salle courante, lues par le dessin d'une ligne. */
	private Map<String, LadybugColor> ladybugColors = Map.of();

	/** @param text écrit avec la police du menu */
	OnlineRoomScreen(ClientMode mode, CharacterViews characters, CenteredText text, ScreenMessages messages,
	        CopyRow copyRow, RoomSettingsMenu settingsMenu) {
		this.copyRow = copyRow;
		this.settingsMenu = settingsMenu;
		this.mode = mode;
		this.text = text;
		this.messages = messages;
		this.countBox = new ControlBox(text.withFont(MenuLayout.CONTROL_FONT));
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
		mode.onlineRoom().flatMap(OnlineRoom::picture).ifPresentOrElse(picture -> draw(g2d, frame, picture),
		        () -> text.oneLine(g2d, frame, messages.get("room.online.opening")));
	}

	private void draw(Graphics2D g2d, ScreenFrame frame, RoomPicture picture) {
		ladybugColors = picture.ladybugColors();
		var belowMenu = settingsMenu.draw(g2d, frame, MenuLayout.top(frame), canChangeSettings());
		var invite = drawInvitation(g2d, frame, picture, belowMenu);
		var room = new RoomFrame(frame, invite.nextTop(), 2 + picture.seats().size());
		room.draw(g2d);
		drawCount(g2d, room.row(0), messages.get("room.online.players"), picture.expectedPlayers());
		drawCount(g2d, room.row(1), messages.get("room.ladybugs"), picture.ladybugCount());
		var seats = picture.seats();
		for (var i = 0; i < seats.size(); i++) {
			seatPainter.draw(g2d, frame, lineOf(seats.get(i)), room.row(2 + i));
		}
		drawFooter(g2d, frame, picture, room.nextTop());
	}

	private boolean canChangeSettings() {
		return mode.onlineRoom().map(OnlineRoom::canChangeSettings).orElse(false);
	}

	/** Le cadre du code et, si le serveur est connu, du lien d'invitation. */
	private RoomFrame drawInvitation(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, int top) {
		var hasLink = !picture.invitation().isEmpty();
		var invite = new RoomFrame(frame, top, hasLink ? 2 : 1);
		invite.draw(g2d);
		copyRow.draw(g2d, invite.row(0), messages.get("room.online.code"), picture.code(), CopyFeedback.Target.CODE,
		        CODE_SIZE);
		if (hasLink) {
			copyRow.draw(g2d, invite.row(1), messages.get("room.online.invitation"), picture.invitation(),
			        CopyFeedback.Target.LINK, LINK_SIZE);
		}
		return invite;
	}

	/** Un nom à gauche, son nombre dans une petite zone à droite. */
	private void drawCount(Graphics2D g2d, Bounds row, String label, int count) {
		var metrics = text.metrics();
		g2d.setFont(metrics.getFont());
		g2d.setColor(Color.white);
		g2d.drawString(label, row.x(), MenuLayout.baselineIn(metrics, row.y(), row.height()));
		countBox.draw(g2d, new Bounds(row.x() + row.width() - COUNT_WIDTH, row.y(), COUNT_WIDTH, row.height()),
		        Integer.toString(count), ControlBox.State.NORMAL);
	}

	private SeatRowPainter.Line lineOf(RoomPicture.Seat seat) {
		var tags = Stream.of(seat.mine() ? messages.get("room.online.you") : "",
		        seat.ready() ? messages.get("room.online.seat.ready") : "").filter(tag -> !tag.isEmpty());
		return new SeatRowPainter.Line(seat.character(), tags.collect(Collectors.joining(" ")), seat.organizer());
	}

	/** Le décompte s'il court, sinon ce qu'il reste à faire ; un refus du serveur passe avant l'aide. */
	private void drawFooter(Graphics2D g2d, ScreenFrame frame, RoomPicture picture, int top) {
		var baseline = MenuLayout.baselineIn(text.metrics(), top, RoomFrame.ROW_HEIGHT);
		if (picture.countdown() > 0) {
			text.line(g2d, frame, messages.withNumber("room.online.countdown", picture.countdown()), baseline,
			        Color.yellow);
		} else if (picture.refusal().isPresent()) {
			text.line(g2d, frame, messages.get(REFUSAL_KEYS.get(picture.refusal().get())), baseline, Color.red);
		} else {
			text.line(g2d, frame, messages.get(nextStepKey(picture)), baseline, Color.white);
		}
		text.line(g2d, frame, messages.get(isReady(picture) ? "room.online.change" : "room.online.help"),
		        baseline + RoomFrame.ROW_HEIGHT, Color.white);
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
