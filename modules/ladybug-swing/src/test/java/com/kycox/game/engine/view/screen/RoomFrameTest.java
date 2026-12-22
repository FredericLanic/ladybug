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

import org.junit.jupiter.api.Test;

import com.kycox.game.snapshot.GameSnapshot;

/** Les cadres de la salle ont les mesures de la page web : 300 pixels, des lignes de 28 séparées de 12. */
class RoomFrameTest {
	private static final int WINDOW_WIDTH = 800;
	private static final int TOP = 78;
	private final ScreenFrame window = ScreenFrame.inWindow(mock(GameSnapshot.class), null, WINDOW_WIDTH, 700);

	@Test
	void theFrameIsCenteredAndRowsStayBetweenItsMargins() {
		var row = new RoomFrame(window, TOP, 2).row(0);

		assertThat(row.x()).isEqualTo((WINDOW_WIDTH - MenuLayout.BOX_WIDTH) / 2 + 10);
		assertThat(row.width()).isEqualTo(MenuLayout.BOX_WIDTH - 20);
		assertThat(row.height()).isEqualTo(RoomFrame.ROW_HEIGHT);
		assertThat(row.y()).isEqualTo(TOP + 12);
	}

	@Test
	void eachRowIsTwelvePixelsBelowThePreviousOne() {
		var frame = new RoomFrame(window, TOP, 3);

		assertThat(frame.row(1).y() - frame.row(0).y()).isEqualTo(RoomFrame.ROW_HEIGHT + 12);
		assertThat(frame.row(2).y() - frame.row(1).y()).isEqualTo(RoomFrame.ROW_HEIGHT + 12);
	}

	@Test
	void theNextFrameStartsEightPixelsBelowTheLastRowsMargin() {
		var frame = new RoomFrame(window, TOP, 1);

		assertThat(frame.nextTop()).isEqualTo(TOP + 12 + RoomFrame.ROW_HEIGHT + 12 + RoomFrame.FRAME_GAP);
	}
}
