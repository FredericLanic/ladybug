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

import java.awt.event.KeyEvent;

import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.tools.GameMainConstants;

import org.junit.jupiter.api.Test;

/** Les douze touches de déplacement, réparties en trois groupes de quatre. */
class DirectionKeysTest {
	@Test
	void arrowsFormTheFirstGroup() {
		assertThat(DirectionKeys.of(KeyEvent.VK_UP)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ARROWS, MenuCommand.UP));
		assertThat(DirectionKeys.of(KeyEvent.VK_DOWN)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ARROWS, MenuCommand.DOWN));
		assertThat(DirectionKeys.of(KeyEvent.VK_LEFT)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ARROWS, MenuCommand.LEFT));
		assertThat(DirectionKeys.of(KeyEvent.VK_RIGHT)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ARROWS, MenuCommand.RIGHT));
	}

	@Test
	void zqsdFormTheSecondGroup() {
		assertThat(DirectionKeys.of(KeyEvent.VK_Z)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ZQSD, MenuCommand.UP));
		assertThat(DirectionKeys.of(KeyEvent.VK_S)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ZQSD, MenuCommand.DOWN));
		assertThat(DirectionKeys.of(KeyEvent.VK_Q)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ZQSD, MenuCommand.LEFT));
		assertThat(DirectionKeys.of(KeyEvent.VK_D)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_ZQSD, MenuCommand.RIGHT));
	}

	@Test
	void ijklFormTheThirdGroup() {
		assertThat(DirectionKeys.of(KeyEvent.VK_I)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_IJKL, MenuCommand.UP));
		assertThat(DirectionKeys.of(KeyEvent.VK_K)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_IJKL, MenuCommand.DOWN));
		assertThat(DirectionKeys.of(KeyEvent.VK_J)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_IJKL, MenuCommand.LEFT));
		assertThat(DirectionKeys.of(KeyEvent.VK_L)).contains(new DirectionKeys.Key(InputSource.KEYBOARD_IJKL, MenuCommand.RIGHT));
	}

	@Test
	void otherKeysAreNotMovements() {
		assertThat(DirectionKeys.of(KeyEvent.VK_ENTER)).isEmpty();
		assertThat(DirectionKeys.of(KeyEvent.VK_P)).isEmpty();
	}

	@Test
	void eachDirectionHasItsPointOnTheMaze() {
		assertThat(DirectionKeys.of(KeyEvent.VK_UP).orElseThrow().point()).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(DirectionKeys.of(KeyEvent.VK_DOWN).orElseThrow().point()).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(DirectionKeys.of(KeyEvent.VK_LEFT).orElseThrow().point()).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(DirectionKeys.of(KeyEvent.VK_RIGHT).orElseThrow().point()).isEqualTo(GameMainConstants.POINT_RIGHT);
	}
}
