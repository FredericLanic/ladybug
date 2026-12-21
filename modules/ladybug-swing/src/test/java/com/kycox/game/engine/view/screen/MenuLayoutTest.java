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
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;

import com.kycox.game.snapshot.GameSnapshot;

/** La disposition du menu, posée d'après la hauteur de la fenêtre comme sur la page web. */
class MenuLayoutTest {
	private static ScreenFrame windowOfHeight(int height) {
		return ScreenFrame.inWindow(mock(GameSnapshot.class, RETURNS_DEEP_STUBS), null, 1920, height);
	}

	@Test
	void aTallWindowCentersTheMenu() {
		assertThat(MenuLayout.top(windowOfHeight(1000))).isEqualTo(500 - 310);
	}

	@Test
	void aShortWindowKeepsRoomForTheChase() {
		assertThat(MenuLayout.top(windowOfHeight(400))).isEqualTo(78);
		assertThat(MenuLayout.chaseTop(windowOfHeight(400))).isZero();
	}

	@Test
	void theChaseTitleAndFirstButtonFollowEachOtherDownTheWindow() {
		var frame = windowOfHeight(1000);

		assertThat(MenuLayout.chaseTop(frame)).isLessThan(MenuLayout.top(frame));
		assertThat(MenuLayout.titleBaseline(frame)).isGreaterThan(MenuLayout.top(frame));
		assertThat(MenuLayout.firstBoxTop(frame)).isGreaterThan(MenuLayout.titleBaseline(frame));
	}
}
