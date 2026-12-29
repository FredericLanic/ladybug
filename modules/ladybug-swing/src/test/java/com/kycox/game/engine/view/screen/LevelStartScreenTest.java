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

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.snapshot.OpeningStep;

class LevelStartScreenTest {
	private final CenteredText text = mock(CenteredText.class);
	private final ScreenMessages messages = mock(ScreenMessages.class);
	private final ScreenFrame frame = mock(ScreenFrame.class, RETURNS_DEEP_STUBS);

	@ParameterizedTest(name = "{0} écrit « {1} »")
	@CsvSource({ "LEVEL, niveau iv", "NONE, niveau iv", "READY, prêt", "THREE, iii", "TWO, ii", "ONE, i" })
	@DisplayName("au départ, l'écran écrit l'étape en cours, les nombres en chiffres romains")
	void writesTheOpeningStep(OpeningStep step, String expected) {
		when(messages.withRomanNumber("level", 4)).thenReturn("niveau iv");
		when(messages.get("ready")).thenReturn("prêt");
		when(frame.snapshot().opening()).thenReturn(step);
		when(frame.snapshot().numLevel()).thenReturn(4);

		new LevelStartScreen(mock(BodiesDrawing.class), mock(LadybugView.class), text, messages).draw(null, frame);

		verify(text).oneLine(isNull(), eq(frame), eq(expected));
	}
}
