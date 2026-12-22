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
import java.util.List;

import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.DesktopMenu;

/**
 * L'entrée « Paramètres » au-dessus de la salle du serveur, comme dans la colonne de la page web, et la lampe et le
 * niveau de départ qui s'ouvrent dessous. Tout se fait à la souris. Seul l'organisateur peut les changer, et plus une
 * fois le décompte lancé : sinon l'entrée est grisée.
 */
final class RoomSettingsMenu {
	/** Les lignes réglables dans la salle ; le nombre de Ladybug a déjà sa place dans le cadre de la salle. */
	private static final List<DesktopMenu.Row> ROWS = List.of(DesktopMenu.Row.LIT_LAMP, DesktopMenu.Row.START_LEVEL);

	private final DesktopMenu menu;
	private final EntryBox entryBox;
	private final ScreenMessages messages;
	private final ClickZones clickZones;

	RoomSettingsMenu(DesktopMenu menu, CenteredText text, ScreenMessages messages, ClickZones clickZones) {
		this.menu = menu;
		this.entryBox = new EntryBox(text);
		this.messages = messages;
		this.clickZones = clickZones;
	}

	/**
	 * Dessine l'entrée, et ses lignes si elles sont ouvertes.
	 *
	 * @param top       le bord haut de l'entrée
	 * @param canChange vrai si ce poste peut changer les réglages
	 * @return le bord haut de ce qui vient dessous
	 */
	int draw(Graphics2D g2d, ScreenFrame frame, int top, boolean canChange) {
		var open = canChange && menu.isRoomSettingsOpen();
		entryBox.draw(g2d, frame, messages.get("menu.settings"), top, stateOf(open, canChange));
		if (canChange) {
			clickZones.add(EntryBox.boundsOf(frame, top), ClickZones.NO_ACTION, menu::toggleRoomSettings);
		}
		if (!open) {
			return MenuLayout.boxTopFrom(top, 1);
		}
		for (var i = 0; i < ROWS.size(); i++) {
			drawRow(g2d, frame, ROWS.get(i), MenuLayout.boxTopFrom(top, 1 + i));
		}
		return MenuLayout.boxTopFrom(top, 1 + ROWS.size());
	}

	private static EntryBox.State stateOf(boolean open, boolean canChange) {
		if (!canChange) {
			return EntryBox.State.UNAVAILABLE;
		}
		return open ? EntryBox.State.SELECTED : EntryBox.State.AVAILABLE;
	}

	private void drawRow(Graphics2D g2d, ScreenFrame frame, DesktopMenu.Row row, int boxTop) {
		entryBox.draw(g2d, frame, RowLabels.of(messages, menu.settings(), row), boxTop, EntryBox.State.AVAILABLE);
		clickZones.add(EntryBox.boundsOf(frame, boxTop), ClickZones.NO_ACTION, () -> menu.clickRoomRow(row));
	}
}
