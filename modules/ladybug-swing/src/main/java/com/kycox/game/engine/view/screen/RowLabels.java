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
import com.kycox.game.menu.MenuSettings;

/** Le texte d'une ligne des réglages : le même dans « Paramètres » du menu et dans la salle du serveur. */
final class RowLabels {
	private RowLabels() {
	}

	static String of(ScreenMessages messages, MenuSettings settings, DesktopMenu.Row row) {
		return switch (row) {
		case LIT_LAMP -> messages.get("menu.lamp") + " " + messages.get(settings.litLamp() ? "menu.on" : "menu.off");
		case START_LEVEL -> messages.withNumber("menu.start.level", settings.startLevel());
		case LADYBUG_COUNT -> messages.withNumber("menu.ladybugs", settings.ladybugCount());
		case RETURN -> messages.get("menu.return");
		};
	}
}
