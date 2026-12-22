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
 * Le menu entier au-dessus de la salle du serveur, comme la colonne de la page web : les entrées, « Multijoueur »
 * choisie, puis la lampe et le niveau de départ de la session. Les entrées ne sont que dessinées ; seul l'organisateur
 * peut changer les réglages, et plus une fois le décompte lancé : sinon ils sont grisés.
 */
final class RoomMenu {
	/** Les lignes réglables dans la salle ; le nombre de Ladybug a déjà sa place dans le cadre de la salle. */
	private static final List<DesktopMenu.Row> ROWS = List.of(DesktopMenu.Row.LIT_LAMP, DesktopMenu.Row.START_LEVEL);

	private final DesktopMenu menu;
	private final EntryBox entryBox;
	private final ScreenMessages messages;
	private final ClickZones clickZones;

	RoomMenu(DesktopMenu menu, CenteredText text, ScreenMessages messages, ClickZones clickZones) {
		this.menu = menu;
		this.entryBox = new EntryBox(text);
		this.messages = messages;
		this.clickZones = clickZones;
	}

	/**
	 * Dessine les entrées du menu, puis les réglages de la session.
	 *
	 * @param top       le bord haut de la première entrée
	 * @param canChange vrai si ce poste peut changer les réglages
	 * @return le bord haut de ce qui vient dessous
	 */
	int draw(Graphics2D g2d, ScreenFrame frame, int top, boolean canChange) {
		var entries = DesktopMenu.Entry.values();
		for (var i = 0; i < entries.length; i++) {
			drawEntry(g2d, frame, entries[i], MenuLayout.boxTopFrom(top, i));
		}
		var firstRowTop = MenuLayout.boxTopFrom(top, entries.length);
		for (var i = 0; i < ROWS.size(); i++) {
			drawRow(g2d, frame, ROWS.get(i), MenuLayout.boxTopFrom(firstRowTop, i), canChange);
		}
		return MenuLayout.boxTopFrom(firstRowTop, ROWS.size());
	}

	private void drawEntry(Graphics2D g2d, ScreenFrame frame, DesktopMenu.Entry entry, int boxTop) {
		var state = entry == DesktopMenu.Entry.WEB_MULTIPLAYER ? EntryBox.State.SELECTED : EntryBox.State.AVAILABLE;
		entryBox.draw(g2d, frame, EntryLabels.of(messages, entry), boxTop, state);
	}

	private void drawRow(Graphics2D g2d, ScreenFrame frame, DesktopMenu.Row row, int boxTop, boolean canChange) {
		var state = canChange ? EntryBox.State.AVAILABLE : EntryBox.State.UNAVAILABLE;
		entryBox.draw(g2d, frame, RowLabels.of(messages, menu.settings(), row), boxTop, state);
		if (canChange) {
			clickZones.add(EntryBox.boundsOf(frame, boxTop), ClickZones.NO_ACTION, () -> menu.clickRoomRow(row));
		}
	}
}
