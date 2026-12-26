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

import com.kycox.game.engine.view.SwingClipboard;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.DesktopMenu;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

/** Spring sait assembler les touches du menu avec le presse-papiers du système. */
class MenuKeysWiringTest {

	@Test
	void theMenuKeysGetTheSystemClipboard() {
		try (var context = new AnnotationConfigApplicationContext()) {
			context.getEnvironment().setActiveProfiles(GuiComponent.PROFILE);
			context.registerBean(DesktopMenu.class, () -> mock(DesktopMenu.class));
			context.register(SwingClipboard.class, MenuKeys.class);
			context.refresh();

			assertThat(context.getBean(MenuKeys.class)).isNotNull();
		}
	}
}
