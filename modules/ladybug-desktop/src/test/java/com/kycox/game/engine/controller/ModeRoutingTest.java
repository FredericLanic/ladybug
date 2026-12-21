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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.menu.OnlineProgress;

import org.junit.jupiter.api.Test;

/** Les ordres vont au jeu du poste ou à la session en ligne, selon le mode ; la salle en ligne s'en va avec Échap. */
class ModeRoutingTest {
	private final ClientMode mode = new ClientMode();
	private final GameModelForController model = mock(GameModelForController.class);
	private final LocalRoom localRoom = mock(LocalRoom.class);
	private final OnlineSession session = mock(OnlineSession.class);
	private final ModeControlTarget target = new ModeControlTarget(mode, new LocalControlTarget(model));
	private final ModeRoomControls room = new ModeRoomControls(mode, localRoom);

	@Test
	void atTheLocalGameOrdersGoToTheLocalModel() {
		target.askToQuitGame();
		target.quitGame();
		target.continueGame();
		target.togglePause();
		target.pauseGame();
		target.resumeGame();
		target.leaveRoom();
		target.toggleGhostCamouflage();
		target.toggleLitLamp();

		verify(model).askForceEndGame();
		verify(model).forceStopGame();
		verify(model).setInGame();
		verify(model).setGameInPause();
		verify(model).pauseGame();
		verify(model).resumeGame();
		verify(model).leaveLobby();
		verify(model).manageGhostCamouflage();
		verify(model).changeLitLampMode();
	}

	@Test
	void inAnOnlineRoomThePhaseIsTheRoomWhateverTheLocalGameSays() {
		mode.enterOnlineRoom(session);

		assertThat(target.phase()).isEqualTo(ControlPhase.ROOM);
	}

	@Test
	void inAnOnlineRoomLeavingQuitsTheSessionAndTheOtherOrdersTouchNothingLocal() {
		mode.enterOnlineRoom(session);

		target.askToQuitGame();
		target.quitGame();
		target.continueGame();
		target.togglePause();
		target.pauseGame();
		target.resumeGame();
		target.toggleGhostCamouflage();
		target.toggleLitLamp();
		target.leaveRoom();

		verifyNoInteractions(model);
		verify(session).leave();
		assertThat(mode.onlineRoom()).isEmpty();
	}

	@Test
	void atTheLocalGameTheLocalPhaseIsGiven() {
		assertThat(target.phase()).isEqualTo(ControlPhase.OTHER);
	}

	@Test
	void atTheLocalGameTheRoomOrdersGoToTheLocalRoom() {
		room.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.LEFT);
		room.join(InputSource.KEYBOARD_ZQSD);
		room.leave(InputSource.KEYBOARD_ZQSD);
		room.contains(InputSource.KEYBOARD_ZQSD);
		room.launchFromKeyboard();
		room.addKeyboardPlayer();
		room.removeLastPlayer();

		verify(localRoom).apply(InputSource.KEYBOARD_ZQSD, MenuCommand.LEFT);
		verify(localRoom).join(InputSource.KEYBOARD_ZQSD);
		verify(localRoom).leave(InputSource.KEYBOARD_ZQSD);
		verify(localRoom).contains(InputSource.KEYBOARD_ZQSD);
		verify(localRoom).launchFromKeyboard();
		verify(localRoom).addKeyboardPlayer();
		verify(localRoom).removeLastPlayer();
	}

	@Test
	void inAnOnlineRoomTheRoomOrdersGoToTheServer() {
		mode.enterOnlineRoom(session);

		room.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.CONFIRM);
		room.launchFromKeyboard();
		room.join(InputSource.XBOX_PAD_1);
		room.leave(InputSource.XBOX_PAD_1);

		verifyNoInteractions(localRoom);
		verify(session, times(2)).launch();
		assertThat(room.contains(InputSource.XBOX_PAD_1)).isTrue();
	}

	@Test
	void theWatcherReadsTheServerAndBringsTheMenuBackWhenTheRoomIsLeft() {
		var menu = new DesktopMenu(mock(MenuActions.class), 30, 4);
		var watcher = new OnlineRoomWatcher(mode, menu);
		mode.enterOnlineRoom(session);
		mode.leaveOnlineRoom();

		watcher.poll();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
	}

	@Test
	void theWatcherShowsAFailureWhenTheLinkIsLost() {
		var actions = mock(MenuActions.class);
		var menu = new DesktopMenu(actions, 30, 4);
		when(actions.isOnlineAvailable()).thenReturn(true);
		menu.apply(MenuCommand.DOWN);
		menu.apply(MenuCommand.DOWN);
		menu.apply(MenuCommand.CONFIRM);
		menu.apply(MenuCommand.CONFIRM); // créer : l'écran d'avancement
		menu.showProgress(OnlineProgress.CONNECTED);
		var watcher = new OnlineRoomWatcher(mode, menu);
		mode.enterOnlineRoom(session);
		when(session.isLost()).thenReturn(true);

		watcher.poll();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_STATUS);
		assertThat(menu.progress()).isEqualTo(OnlineProgress.UNREACHABLE);
	}

	@Test
	void anUnreadableMessageAbandonsTheRoomInsteadOfBreakingTheLoop() {
		var menu = new DesktopMenu(mock(MenuActions.class), 30, 4);
		mode.enterOnlineRoom(session);
		doThrow(new IllegalStateException("bad")).when(session).drain();

		new OnlineRoomWatcher(mode, menu).poll();

		assertThat(mode.onlineRoom()).isEmpty();
		verify(session).disconnect();
		assertThat(menu.progress()).isEqualTo(OnlineProgress.CONNECTING);
	}

	@Test
	void abandoningWithoutARoomDoesNothing() {
		mode.abandonOnlineRoom();

		assertThat(mode.takeClosure()).isEmpty();
	}

	@Test
	void theWatcherDoesNothingAtTheLocalGame() {
		var menu = new DesktopMenu(mock(MenuActions.class), 30, 4);

		new OnlineRoomWatcher(mode, menu).poll();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}
}
