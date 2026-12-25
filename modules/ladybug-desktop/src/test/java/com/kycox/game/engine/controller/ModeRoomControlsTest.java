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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;

import org.junit.jupiter.api.Test;

/** Les ordres de salle vont à la salle du poste ou à celle du serveur, selon le mode. */
class ModeRoomControlsTest {
	private final ClientMode mode = new ClientMode(session -> mock(OnlineGame.class));
	private final LocalRoomKeys localRoom = mock(LocalRoomKeys.class);
	private final OnlineSession session = mock(OnlineSession.class);
	private final ModeRoomControls room = new ModeRoomControls(mode, localRoom);

	@Test
	void atTheLocalGameACommandGoesToTheLocalRoom() {
		room.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.LEFT);

		verify(localRoom).apply(InputSource.KEYBOARD_ZQSD, MenuCommand.LEFT);
	}

	@Test
	void atTheLocalGameJoiningAndLeavingGoToTheLocalRoom() {
		room.join(InputSource.KEYBOARD_ZQSD);
		room.leave(InputSource.KEYBOARD_ZQSD);
		room.contains(InputSource.KEYBOARD_ZQSD);

		verify(localRoom).join(InputSource.KEYBOARD_ZQSD);
		verify(localRoom).leave(InputSource.KEYBOARD_ZQSD);
		verify(localRoom).contains(InputSource.KEYBOARD_ZQSD);
	}

	@Test
	void atTheLocalGameTheKeyboardKeysGoToTheLocalRoom() {
		room.launchFromKeyboard();
		room.addKeyboardPlayer();
		room.removeLastPlayer();

		verify(localRoom).launchFromKeyboard();
		verify(localRoom).addKeyboardPlayer();
		verify(localRoom).removeLastPlayer();
	}

	@Test
	void inAnOnlineRoomTheOrdersGoToTheServer() {
		mode.enterOnlineRoom(session);

		room.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.CONFIRM);
		room.launchFromKeyboard();

		verify(session, times(2)).launch();
		verifyNoInteractions(localRoom);
	}

	@Test
	void inAnOnlineRoomAnUnpluggedDeviceKeepsItsPlace() {
		mode.enterOnlineRoom(session);

		room.leave(InputSource.XBOX_PAD_1);

		assertThat(room.contains(InputSource.XBOX_PAD_1)).isTrue();
		verifyNoInteractions(localRoom);
	}
}
