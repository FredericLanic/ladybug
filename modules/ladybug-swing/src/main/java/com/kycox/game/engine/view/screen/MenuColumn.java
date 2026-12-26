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

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.DesktopMenu;

/**
 * La colonne du menu, comme celle de la page web : le titre, puis les entrées l'une sous l'autre. Une partie peut
 * s'ouvrir juste sous l'une d'elles, avec un espace avant et après. La colonne place ; ceux qui l'utilisent dessinent
 * les entrées et la partie.
 */
final class MenuColumn {
	private static final String TITLE = "Ladybug";

	/** Une partie qui s'ouvre sous une entrée. */
	@FunctionalInterface
	interface OpenPart {
		/** Dessine la partie à partir de ce bord haut, et rend son bord bas. */
		int draw(Graphics2D g2d, ScreenFrame frame, int top);
	}

	/** La partie ouverte et l'entrée sous laquelle elle s'insère. */
	record OpenSection(DesktopMenu.Entry under, OpenPart part) {
	}

	/** Dessine une entrée dont voici le bord haut. */
	@FunctionalInterface
	interface EntryPainter {
		void draw(DesktopMenu.Entry entry, int boxTop);
	}

	private final CenteredText text;
	private final LadybugView ladybug;

	MenuColumn(CenteredText text, LadybugView ladybug) {
		this.text = text;
		this.ladybug = ladybug;
	}

	void drawTitle(Graphics2D g2d, ScreenFrame frame) {
		text.title(g2d, frame, TITLE, MenuLayout.titleBaseline(frame),
		        ladybug.getStaticView(ChaseStrip.MENU_LADYBUG_COLOR));
	}

	/** Dessine les entrées et la partie ouverte ; rend le bord haut de ce qui vient dessous. */
	int drawEntries(Graphics2D g2d, ScreenFrame frame, Optional<OpenSection> open, EntryPainter painter) {
		var top = MenuLayout.firstBoxTop(frame);
		for (var entry : DesktopMenu.Entry.values()) {
			painter.draw(entry, top);
			top = MenuLayout.boxTopFrom(top, 1);
			if (open.filter(section -> section.under() == entry).isPresent()) {
				top = open.get().part().draw(g2d, frame, top + MenuLayout.SECTION_GAP) + MenuLayout.SECTION_GAP;
			}
		}
		return top;
	}
}
