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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.snapshot.GameSnapshot;

import org.junit.jupiter.api.Test;

/** La place des entrées de la colonne, avec et sans partie ouverte. */
class MenuColumnTest {
	private static final int PART_HEIGHT = 100;

	private final ScreenFrame frame = ScreenFrame.inWindow(mock(GameSnapshot.class), null, 720, 720);
	private final MenuColumn column = new MenuColumn(mock(CenteredText.class), mock(LadybugView.class));
	private final List<Integer> entryTops = new ArrayList<>();
	private final List<Integer> partTops = new ArrayList<>();

	private int draw(Optional<MenuColumn.OpenSection> open) {
		return column.drawEntries(mock(Graphics2D.class), frame, open, (entry, top) -> entryTops.add(top));
	}

	@Test
	void theEntriesFollowEachOtherWhenNothingIsOpen() {
		var below = draw(Optional.empty());

		assertThat(entryTops).containsExactly(167, 213, 259, 305, 351);
		assertThat(below).isEqualTo(397);
	}

	@Test
	void theOpenPartPushesTheNextEntriesDownWithAGapOnBothSides() {
		MenuColumn.OpenPart part = (g2d, screen, top) -> {
			partTops.add(top);
			return top + PART_HEIGHT;
		};

		draw(Optional.of(new MenuColumn.OpenSection(DesktopMenu.Entry.LOCAL_MULTIPLAYER, part)));

		assertThat(partTops).containsExactly(317);
		assertThat(entryTops).containsExactly(167, 213, 259, 429, 475);
	}
}
