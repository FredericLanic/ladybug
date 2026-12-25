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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.kycox.game.engine.model.GameModel;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;

/** La salle du poste se règle à la souris : les touches ne font que revenir au menu. */
class LocalRoomKeysTest {
	private final LocalRoom room = mock(LocalRoom.class);
	private final GameModel gameModel = mock(GameModel.class);
	private final LocalRoomKeys keys = new LocalRoomKeys(room, gameModel);

	@Test
	void backReturnsToTheMenu() {
		keys.apply(InputSource.KEYBOARD_ARROWS, MenuCommand.BACK);

		verify(gameModel).leaveLobby();
	}

	@Test
	void noOtherKeyTouchesTheRoom() {
		keys.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.CONFIRM);
		keys.join(InputSource.KEYBOARD_ZQSD);
		keys.launchFromKeyboard();
		keys.addKeyboardPlayer();
		keys.removeLastPlayer();

		verifyNoInteractions(room, gameModel);
	}

	@Test
	void anUnpluggedPadLosesItsSeat() {
		when(room.contains(InputSource.XBOX_PAD_1)).thenReturn(true);

		assertThat(keys.contains(InputSource.XBOX_PAD_1)).isTrue();
		keys.leave(InputSource.XBOX_PAD_1);

		verify(room).loseDevice(InputSource.XBOX_PAD_1);
	}
}
