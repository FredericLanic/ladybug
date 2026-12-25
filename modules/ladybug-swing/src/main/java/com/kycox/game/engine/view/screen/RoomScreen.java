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
import java.util.Optional;

import com.kycox.game.menu.DesktopMenu;

/**
 * La salle du poste dans le menu, comme pour les autres parties ouvertes : la poursuite, le titre, les entrées, et la
 * salle sous « Sur ce poste ». Les entrées ne sont que dessinées : la salle se pilote au clavier et aux manettes.
 */
final class RoomScreen implements GameScreen {
	private final DesktopMenu menu;
	private final MenuColumn column;
	private final ChaseStrip chaseStrip;
	private final EntryBox entryBox;
	private final ScreenMessages messages;
	private final MenuColumn.OpenSection room;

	/** @param text écrit avec la police du menu */
	RoomScreen(DesktopMenu menu, LocalRoomPart roomPart, MenuColumn column, ChaseStrip chaseStrip, CenteredText text,
	        ScreenMessages messages) {
		this.menu = menu;
		this.column = column;
		this.chaseStrip = chaseStrip;
		this.entryBox = new EntryBox(text);
		this.messages = messages;
		this.room = new MenuColumn.OpenSection(DesktopMenu.Entry.LOCAL_MULTIPLAYER, roomPart);
	}

	/** La salle est sur fond noir, comme la page web : pas de labyrinthe derrière elle. */
	@Override
	public boolean showsMaze() {
		return false;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		chaseStrip.draw(g2d, frame, MenuLayout.chaseTop(frame));
		column.drawTitle(g2d, frame);
		column.drawEntries(g2d, frame, Optional.of(room),
		        (entry, boxTop) -> entryBox.draw(g2d, frame, EntryLabels.of(messages, entry), boxTop, stateOf(entry)));
	}

	private EntryBox.State stateOf(DesktopMenu.Entry entry) {
		if (entry == room.under()) {
			return EntryBox.State.SELECTED;
		}
		return menu.isAvailable(entry) ? EntryBox.State.AVAILABLE : EntryBox.State.UNAVAILABLE;
	}
}
