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
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.kycox.game.snapshot.GameSnapshot;

/** La zone de dessin d'un écran : celle du labyrinthe, ou toute la fenêtre pour un écran qui s'en passe. */
class ScreenFrameTest {
	private final GameSnapshot snapshot = mock(GameSnapshot.class, RETURNS_DEEP_STUBS);

	ScreenFrameTest() {
		when(snapshot.maze().nbrBlocksByLine()).thenReturn(15);
		when(snapshot.maze().nbrLines()).thenReturn(10);
	}

	@Test
	void byDefaultTheAreaIsTheMaze() {
		var frame = new ScreenFrame(snapshot, null);

		assertThat(frame.width()).isEqualTo(15 * 48);
		assertThat(frame.height()).isEqualTo(10 * 48);
		assertThat(frame.middleY()).isEqualTo(5 * 48);
	}

	@Test
	void aScreenWithoutMazeGetsTheWholeWindow() {
		var frame = ScreenFrame.inWindow(snapshot, null, 1920, 1000);

		assertThat(frame.width()).isEqualTo(1920);
		assertThat(frame.height()).isEqualTo(1000);
		assertThat(frame.middleY()).isEqualTo(500);
	}
}
