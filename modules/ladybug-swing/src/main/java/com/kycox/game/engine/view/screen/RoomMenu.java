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

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.DesktopMenu;

/**
 * Le menu autour d'une salle, comme pour les autres parties ouvertes : la poursuite, le titre, les entrées, et la salle
 * sous la sienne. Cliquer une entrée quitte la salle.
 */
final class RoomMenu {
	private final DesktopMenu menu;
	private final MenuColumn column;
	private final ChaseStrip chaseStrip;
	private final EntryBox entryBox;
	private final ScreenMessages messages;
	private final ClickZones clickZones;
	private final SoundButton soundButton;

	/** @param text écrit avec la police du menu */
	RoomMenu(DesktopMenu menu, MenuColumn column, ChaseStrip chaseStrip, CenteredText text, ScreenMessages messages,
	        ClickZones clickZones, SoundButton soundButton) {
		this.soundButton = soundButton;
		this.clickZones = clickZones;
		this.menu = menu;
		this.column = column;
		this.chaseStrip = chaseStrip;
		this.entryBox = new EntryBox(text);
		this.messages = messages;
	}

	void draw(Graphics2D g2d, ScreenFrame frame, MenuColumn.OpenSection room) {
		chaseStrip.draw(g2d, frame, MenuLayout.chaseTop(frame));
		soundButton.draw(g2d);
		column.drawTitle(g2d, frame);
		column.drawEntries(g2d, frame, Optional.of(room),
		        (entry, boxTop) -> drawEntry(g2d, frame, entry, boxTop, room.under()));
	}

	private void drawEntry(Graphics2D g2d, ScreenFrame frame, DesktopMenu.Entry entry, int boxTop,
	        DesktopMenu.Entry open) {
		entryBox.draw(g2d, frame, EntryLabels.of(messages, entry), boxTop, stateOf(entry, open));
		if (menu.isAvailable(entry)) {
			clickZones.add(EntryBox.boundsOf(frame, boxTop), ClickZones.NO_ACTION,
			        () -> menu.clickFromRoom(open, entry));
		}
	}

	private EntryBox.State stateOf(DesktopMenu.Entry entry, DesktopMenu.Entry open) {
		if (entry == open) {
			return EntryBox.State.SELECTED;
		}
		return menu.isAvailable(entry) ? EntryBox.State.AVAILABLE : EntryBox.State.UNAVAILABLE;
	}
}
