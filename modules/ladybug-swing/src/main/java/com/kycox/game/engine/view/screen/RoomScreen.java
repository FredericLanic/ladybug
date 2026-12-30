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

import com.kycox.game.menu.DesktopMenu;

/** La salle du poste, ouverte dans le menu sous « Sur ce poste ». */
final class RoomScreen implements GameScreen {
	private final RoomMenu roomMenu;
	private final MenuColumn.OpenSection room;

	RoomScreen(RoomMenu roomMenu, LocalRoomPart roomPart) {
		this.roomMenu = roomMenu;
		this.room = new MenuColumn.OpenSection(DesktopMenu.Entry.LOCAL_MULTIPLAYER, roomPart);
	}

	/** La salle est sur fond noir, comme la page web : pas de labyrinthe derrière elle. */
	@Override
	public boolean showsMaze() {
		return false;
	}

	@Override
	public boolean showsChase() {
		return true;
	}

	@Override
	public void draw(Graphics2D g2d, ScreenFrame frame) {
		roomMenu.draw(g2d, frame, room);
	}
}
