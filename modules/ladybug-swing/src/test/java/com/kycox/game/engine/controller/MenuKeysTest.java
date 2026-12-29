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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuCommand;

import java.awt.event.KeyEvent;
import java.util.Optional;

import javax.swing.JPanel;

import org.junit.jupiter.api.Test;

/** Les touches du menu disent si elles ont servi : les autres restent aux commandes communes (aide, son, debug). */
class MenuKeysTest {
	private static final JPanel SOURCE = new JPanel();

	private final DesktopMenu menu = mock(DesktopMenu.class);
	private final MenuKeys menuKeys = new MenuKeys(menu, Optional::empty);

	private boolean handle(int keyCode) {
		return menuKeys.handle(
		        new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
	}

	@Test
	void aMenuKeyIsUsedByTheMenu() {
		assertThat(handle(KeyEvent.VK_ENTER)).isTrue();

		verify(menu).apply(MenuCommand.CONFIRM);
	}

	@Test
	void aKeyUnknownToTheMenuIsLeftToTheCommonKeys() {
		assertThat(handle(KeyEvent.VK_F1)).isFalse();
	}

	@Test
	void everyKeyIsUsedWhileTheCodeIsTyped() {
		when(menu.isEnteringCode()).thenReturn(true);

		assertThat(handle(KeyEvent.VK_F1)).isTrue();
	}
}
