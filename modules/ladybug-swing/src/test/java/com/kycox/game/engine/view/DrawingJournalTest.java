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
package com.kycox.game.engine.view;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DrawingJournalTest {
	@Test
	@DisplayName("le journal ignore les appels venus d'un autre fil, comme ceux du ramasse-miettes")
	void onlyThePainterThreadIsRecorded() throws InterruptedException {
		var journal = new StringBuilder();
		var graphics = DrawingJournal.recordingGraphics(journal, "vue");
		var otherThread = new Thread(graphics::dispose);

		graphics.fillRect(1, 2, 3, 4);
		otherThread.start();
		otherThread.join();

		assertThat(journal).hasToString("vue fillRect 1 2 3 4\n");
	}
}
