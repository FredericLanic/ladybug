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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;

import java.awt.event.KeyEvent;

import javax.swing.JPanel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Ce que les touches demandent à la salle ; la salle du poste en ignore la plupart, celle du serveur les suit. */
class KeyboardControllerRoomTest {
	private static final JPanel SOURCE = new JPanel();

	private final ControlTarget target = mock(ControlTarget.class);
	private final RoomControls room = mock(RoomControls.class);
	private final LocalPreferences preferences = new LocalPreferences();
	private final KeyboardController keyboard = new KeyboardController(target, mock(GameProperties.class), preferences,
	        mock(GameMessaging.class), mock(PlayerInputs.class), mock(MenuKeys.class), room);

	@BeforeEach
	void enterTheRoom() {
		when(target.phase()).thenReturn(ControlPhase.ROOM);
	}

	private void press(int keyCode) {
		press(keyCode, KeyEvent.CHAR_UNDEFINED);
	}

	private void type(char typed) {
		press(KeyEvent.VK_UNDEFINED, typed);
	}

	private void press(int keyCode, char typed) {
		keyboard.keyPressed(new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, 0, keyCode, typed));
	}

	/** « = » est la touche « + » sans Maj. */
	@ParameterizedTest
	@ValueSource(chars = { '+', '=' })
	void plusAddsAPlayer(char plus) {
		type(plus);

		verify(room).addKeyboardPlayer();
		verify(room, never()).removeLastPlayer();
	}

	@Test
	void minusRemovesAPlayer() {
		type('-');

		verify(room).removeLastPlayer();
		verify(room, never()).addKeyboardPlayer();
	}

	@Test
	void anotherCharacterAsksNothing() {
		type('x');

		verifyNoInteractions(room);
	}

	@ParameterizedTest
	@CsvSource({ KeyEvent.VK_LEFT + ", KEYBOARD_ARROWS, LEFT", KeyEvent.VK_D + ", KEYBOARD_ZQSD, RIGHT",
	        KeyEvent.VK_I + ", KEYBOARD_IJKL, UP" })
	void aDirectionKeyGivesItsCommandInTheNameOfItsGroup(int keyCode, InputSource group, MenuCommand command) {
		press(keyCode);

		verify(room).apply(group, command);
	}

	@Test
	void enterLaunchesTheGameWithoutSwitchingTheDebugMode() {
		var debugBefore = preferences.isDebugMode();

		press(KeyEvent.VK_ENTER);

		verify(room).launchFromKeyboard();
		assertThat(preferences.isDebugMode()).isEqualTo(debugBefore);
	}

	@Test
	void spaceMakesTheArrowsJoin() {
		press(KeyEvent.VK_SPACE);

		verify(room).join(InputSource.KEYBOARD_ARROWS);
	}
}
