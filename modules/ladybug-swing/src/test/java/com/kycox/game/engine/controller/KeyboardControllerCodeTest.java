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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Optional;
import javax.swing.JPanel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** La saisie du code de session au clavier : les lettres vont dans les cases, les flèches gauche et droite changent de case. */
class KeyboardControllerCodeTest {
	private static final JPanel SOURCE = new JPanel();

	private final MenuActions actions = mock(MenuActions.class);
	private final DesktopMenu menu = new DesktopMenu(actions, 30);
	private Optional<String> clipboard = Optional.empty();
	private final ControlTarget target = mock(ControlTarget.class);
	private final KeyboardController keyboard = new KeyboardController(target, mock(GameProperties.class),
	        new LocalPreferences(), mock(GameMessaging.class), mock(PlayerInputs.class),
	        new MenuKeys(menu, () -> clipboard), mock(RoomControls.class));

	@BeforeEach
	void giveTheHandToTheCode() {
		when(target.phase()).thenReturn(ControlPhase.MENU);
		when(actions.isOnlineAvailable()).thenReturn(true);
		menu.apply(MenuCommand.DOWN);
		menu.apply(MenuCommand.CONFIRM); // multijoueur web
		menu.apply(MenuCommand.DOWN);
		assertThat(menu.isEnteringCode()).isTrue();
	}

	private void press(int keyCode, char typed) {
		keyboard.keyPressed(new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, 0, keyCode, typed));
	}

	@Test
	void lettersFillTheCellsEvenWhenTheyAreMovementKeys() {
		press(KeyEvent.VK_K, 'k');
		press(KeyEvent.VK_Z, 'z');
		press(KeyEvent.VK_3, '3');

		assertThat(menu.code().cells()).isEqualTo("KZ3_");
	}

	@Test
	void leftAndRightArrowsMoveBetweenCells() {
		press(KeyEvent.VK_K, 'k');
		press(KeyEvent.VK_LEFT, KeyEvent.CHAR_UNDEFINED);
		press(KeyEvent.VK_A, 'a');

		assertThat(menu.code().cells()).isEqualTo("A___");
	}

	@Test
	void upAndDownArrowsLeaveTheCodeForTheOtherButton() {
		press(KeyEvent.VK_UP, KeyEvent.CHAR_UNDEFINED);

		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.CREATE);
		assertThat(menu.code().cells()).isEqualTo("____");
	}

	private void pressControlV() {
		keyboard.keyPressed(new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, InputEvent.CTRL_DOWN_MASK, KeyEvent.VK_V,
		        '\u0016'));
	}

	@Test
	void controlVPastesTheCodeThatEnterThenSends() {
		clipboard = Optional.of("k3m9");

		pressControlV();
		press(KeyEvent.VK_ENTER, '\n');

		verify(actions).joinOnline(eq("K3M9"), any());
	}

	@Test
	void commandVPastesTheCodeOnAMac() {
		clipboard = Optional.of("K3M9");

		keyboard.keyPressed(
		        new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, InputEvent.META_DOWN_MASK, KeyEvent.VK_V, 'v'));

		assertThat(menu.code().cells()).isEqualTo("K3M9");
	}

	@Test
	void controlVWithNothingToPasteChangesNothing() {
		press(KeyEvent.VK_K, 'k');

		pressControlV();

		assertThat(menu.code().cells()).isEqualTo("K___");
	}

	@Test
	void vAloneIsALetterOfTheCode() {
		clipboard = Optional.of("K3M9");

		press(KeyEvent.VK_V, 'v');

		assertThat(menu.code().cells()).isEqualTo("V___");
	}

	@Test
	void backspaceErases() {
		press(KeyEvent.VK_K, 'k');

		press(KeyEvent.VK_BACK_SPACE, '\b');

		assertThat(menu.code().cells()).isEqualTo("____");
	}

	@Test
	void enterSendsACompleteCode() {
		"k3m9".chars().forEach(letter -> press(KeyEvent.VK_UNDEFINED, (char) letter));

		press(KeyEvent.VK_ENTER, '\n');

		verify(actions).joinOnline(eq("K3M9"), any());
	}

	@Test
	void escapeClosesTheFrames() {
		press(KeyEvent.VK_ESCAPE, KeyEvent.CHAR_UNDEFINED);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}
}
