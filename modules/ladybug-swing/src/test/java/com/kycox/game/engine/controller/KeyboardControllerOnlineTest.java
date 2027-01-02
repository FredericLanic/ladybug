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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.GameMainConstants;

import java.awt.event.KeyEvent;

import javax.swing.JPanel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Le clavier pendant une partie en ligne : le jeu du poste, en sommeil derrière elle, ne bouge pas. */
class KeyboardControllerOnlineTest {
	private static final JPanel SOURCE = new JPanel();

	private final OnlineGame onlineGame = mock(OnlineGame.class);
	private final ClientMode mode = new ClientMode(session -> onlineGame);
	private final GameModelForController localModel = mock(GameModelForController.class);
	private final PlayerInputs inputs = mock(PlayerInputs.class);
	private final KeyboardController keyboard = new KeyboardController(
	        new ModeControlTarget(mode, new LocalControlTarget(localModel, inputs)), mock(GameProperties.class),
	        new LocalPreferences(), mock(GameMessaging.class), inputs, mock(MenuKeys.class), mock(RoomControls.class));

	@BeforeEach
	void playOnline() {
		mode.enterOnlineRoom(mock(OnlineSession.class));
		when(onlineGame.isPlaying()).thenReturn(true);
	}

	private void press(int keyCode) {
		keyboard.keyPressed(new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
	}

	@ParameterizedTest
	@ValueSource(ints = { KeyEvent.VK_P, KeyEvent.VK_PAUSE, KeyEvent.VK_F6, KeyEvent.VK_F7 })
	void theKeysOfTheLocalGameTouchNothingLocal(int keyCode) {
		press(keyCode);

		verifyNoInteractions(localModel);
	}

	@Test
	void takingAWaitingCharacterStillMovesButResumesNothingLocal() {
		when(inputs.resume(InputSource.KEYBOARD_ARROWS)).thenReturn(true);

		press(KeyEvent.VK_UP);

		verify(inputs).resume(InputSource.KEYBOARD_ARROWS);
		verify(onlineGame).move(InputSource.KEYBOARD_ARROWS, GameMainConstants.POINT_UP);
		verifyNoInteractions(localModel);
	}
}
