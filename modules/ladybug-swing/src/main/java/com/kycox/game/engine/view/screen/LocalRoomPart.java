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

import java.awt.Graphics2D;

import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.ClickZones.Bounds;

/**
 * La salle du poste, telle qu'elle s'ouvre sous son entrée du menu : un cadre avec le nombre de joueurs et de Ladybug,
 * une ligne par joueur (son personnage et sa commande, à changer avec les chevrons), puis « Jouer ».
 */
final class LocalRoomPart implements MenuColumn.OpenPart {
	/** Les lignes du nombre de joueurs et de Ladybug. */
	private static final int COUNT_ROWS = 2;
	/** La ligne du bouton « Jouer ». */
	private static final int PLAY_ROWS = 1;
	private static final int ICON_SIZE = 20;
	private static final int ICON_GAP = 4;
	private static final int SELECTOR_GAP = 8;
	private static final int CHARACTER_WIDTH = 108;

	private final LocalRoom room;
	private final ScreenMessages messages;
	private final SeatRowPainter characters;
	private final CountRow countRow;
	private final Selector selector;
	private final ControlBox playButton;
	private final ClickZones clickZones;

	LocalRoomPart(LocalRoom room, CharacterViews characterViews, CenteredText text, ScreenMessages messages,
	        ClickZones clickZones) {
		this.room = room;
		this.messages = messages;
		var controls = text.withFont(MenuLayout.CONTROL_FONT);
		this.characters = new SeatRowPainter(characterViews, controls, messages, SeatRowPainter::fromPhoto);
		this.countRow = new CountRow(text, clickZones);
		this.selector = new Selector(controls, clickZones);
		this.playButton = new ControlBox(text);
		this.clickZones = clickZones;
	}

	@Override
	public int draw(Graphics2D g2d, ScreenFrame frame, int top) {
		var seats = room.seats();
		var box = RoomFrame.tight(frame, top, COUNT_ROWS + seats.size() + PLAY_ROWS);
		box.draw(g2d);
		countRow.draw(g2d, box.row(0), messages.get("room.players"), players(seats.size()));
		countRow.draw(g2d, box.row(1), messages.get("room.ladybugs"), ladybugs());
		for (var i = 0; i < seats.size(); i++) {
			drawSeat(g2d, frame, seats.get(i), box.row(COUNT_ROWS + i));
		}
		drawPlayButton(g2d, box.row(COUNT_ROWS + seats.size()));
		return box.bottom();
	}

	private Counter players(int seated) {
		return new Counter(seated, Counter.when(room.canRemovePlayer(), room::removeLastPlayer),
		        Counter.when(room.canAddPlayer(), room::addPlayer));
	}

	private Counter ladybugs() {
		return new Counter(room.ladybugCount(),
		        Counter.when(room.canRemoveLadybug(), () -> room.changeLadybugCount(-1)),
		        Counter.when(room.canAddLadybug(), () -> room.changeLadybugCount(1)));
	}

	/** L'image du personnage, son sélecteur, puis celui de la commande. */
	private void drawSeat(Graphics2D g2d, ScreenFrame frame, LocalRoom.Seat seat, Bounds row) {
		characters.imageOf(seat.character(), frame).ifPresent(image -> g2d.drawImage(image, row.x(),
		        row.y() + (row.height() - ICON_SIZE) / 2, ICON_SIZE, ICON_SIZE, null));
		var character = new Bounds(row.x() + ICON_SIZE + ICON_GAP, row.y(), CHARACTER_WIDTH, row.height());
		selector.draw(g2d, character, characters.nameOf(seat.character()),
		        () -> room.selectCharacter(seat.device(), -1), () -> room.selectCharacter(seat.device(), 1));
		var deviceLeft = character.x() + character.width() + SELECTOR_GAP;
		var device = new Bounds(deviceLeft, row.y(), row.x() + row.width() - deviceLeft, row.height());
		selector.draw(g2d, device, messages.get("room.device." + seat.device().name()),
		        () -> room.selectDevice(seat.device(), -1), () -> room.selectDevice(seat.device(), 1));
	}

	private void drawPlayButton(Graphics2D g2d, Bounds row) {
		var possible = room.canLaunch();
		playButton.draw(g2d, row, messages.get("room.play"),
		        possible ? ControlBox.State.FOCUSED : ControlBox.State.DISABLED);
		if (possible) {
			clickZones.add(row, ClickZones.NO_ACTION, room::launch);
		}
	}
}
