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

import com.kycox.game.menu.DesktopMenu;

/** Le texte d'une entrée du menu : le même dans le menu d'accueil et dans la salle du serveur. */
final class EntryLabels {
	private EntryLabels() {
	}

	static String of(ScreenMessages messages, DesktopMenu.Entry entry) {
		return messages.get(switch (entry) {
		case SOLO -> "menu.solo";
		case LOCAL_MULTIPLAYER -> "menu.multiplayer.local";
		case WEB_MULTIPLAYER -> "menu.multiplayer.web";
		case SETTINGS -> "menu.settings";
		case CREDITS -> "menu.credits";
		});
	}
}
