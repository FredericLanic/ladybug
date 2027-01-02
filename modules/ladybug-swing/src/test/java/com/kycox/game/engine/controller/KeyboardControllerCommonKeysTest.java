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
package com.kycox.game.engine.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;

import java.awt.event.KeyEvent;
import java.util.Optional;

import javax.swing.JPanel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Les touches communes hors du menu, et la reprise d'un personnage qui attend sa manette. */
class KeyboardControllerCommonKeysTest {
	private static final JPanel SOURCE = new JPanel();

	private final ControlTarget target = mock(ControlTarget.class);
	private final LocalGameControls localGame = mock(LocalGameControls.class);
	private final GameMessaging messaging = mock(GameMessaging.class);
	private final PlayerInputs inputs = mock(PlayerInputs.class);
	private final LocalPreferences preferences = new LocalPreferences();
	private final KeyboardController keyboard = new KeyboardController(target, mock(GameProperties.class), preferences,
	        messaging, inputs, mock(MenuKeys.class), mock(RoomControls.class));

	private void pressDuring(ControlPhase phase, int keyCode) {
		when(target.phase()).thenReturn(phase);
		when(target.localGame()).thenReturn(Optional.of(localGame));
		keyboard.keyPressed(new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
	}

	@ParameterizedTest
	@EnumSource(names = { "GAME", "QUIT_QUESTION", "OTHER" })
	void f1ShowsTheHelpOutsideTheMenuAndTheRoom(ControlPhase phase) {
		pressDuring(phase, KeyEvent.VK_F1);

		assertThat(preferences.isShowHelpForKeys()).isTrue();
	}

	@Test
	void f2AnnouncesTheNewSoundMode() {
		var soundBefore = preferences.isSoundActive();

		pressDuring(ControlPhase.OTHER, KeyEvent.VK_F2);

		verify(messaging).addSoundMode(!soundBefore);
	}

	@Test
	void takingAWaitingCharacterResumesTheGame() {
		when(inputs.resume(InputSource.KEYBOARD_ARROWS)).thenReturn(true);

		pressDuring(ControlPhase.GAME, KeyEvent.VK_UP);

		verify(localGame).resumeGame();
	}

	@Test
	void movingDoesNotResumeTheGameWhenNoCharacterWaits() {
		pressDuring(ControlPhase.GAME, KeyEvent.VK_UP);

		verify(localGame, never()).resumeGame();
	}
}
