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
 * Le menu autour d'une salle, comme pour les autres parties ouvertes : la poursuite, le titre, les entrées, et la salle
 * sous la sienne. Les entrées ne sont que dessinées : on quitte une salle au clavier ou à la manette.
 */
final class RoomMenu {
	private final DesktopMenu menu;
	private final MenuColumn column;
	private final ChaseStrip chaseStrip;
	private final EntryBox entryBox;
	private final ScreenMessages messages;

	/** @param text écrit avec la police du menu */
	RoomMenu(DesktopMenu menu, MenuColumn column, ChaseStrip chaseStrip, CenteredText text, ScreenMessages messages) {
		this.menu = menu;
		this.column = column;
		this.chaseStrip = chaseStrip;
		this.entryBox = new EntryBox(text);
		this.messages = messages;
	}

	void draw(Graphics2D g2d, ScreenFrame frame, MenuColumn.OpenSection room) {
		chaseStrip.draw(g2d, frame, MenuLayout.chaseTop(frame));
		column.drawTitle(g2d, frame);
		column.drawEntries(g2d, frame, Optional.of(room), (entry, boxTop) -> entryBox.draw(g2d, frame,
		        EntryLabels.of(messages, entry), boxTop, stateOf(entry, room.under())));
	}

	private EntryBox.State stateOf(DesktopMenu.Entry entry, DesktopMenu.Entry open) {
		if (entry == open) {
			return EntryBox.State.SELECTED;
		}
		return menu.isAvailable(entry) ? EntryBox.State.AVAILABLE : EntryBox.State.UNAVAILABLE;
	}
}
