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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.menu.OnlineProgress;

import org.junit.jupiter.api.Test;

/** À chaque réveil, le serveur est lu et le menu suit la fermeture de la salle. */
class OnlineRoomWatcherTest {
	private final OnlineGame game = mock(OnlineGame.class);
	private final ClientMode mode = new ClientMode(opened -> game);
	private final OnlineSession session = mock(OnlineSession.class);
	private final MenuActions actions = mock(MenuActions.class);
	private final DesktopMenu menu = new DesktopMenu(actions, 30, 4);
	private final OnlineRoomWatcher watcher = new OnlineRoomWatcher(mode, menu);

	/** Le menu comme quand la salle vient de s'ouvrir : sur l'écran d'avancement, « connecté ». */
	private void menuOnTheConnectedScreen() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		menu.apply(MenuCommand.DOWN);
		menu.apply(MenuCommand.DOWN);
		menu.apply(MenuCommand.CONFIRM);
		menu.apply(MenuCommand.CONFIRM);
		menu.showProgress(OnlineProgress.CONNECTED);
	}

	@Test
	void whenTheRoomIsLeftTheMenuComesBackToTheOnlineScreen() {
		mode.enterOnlineRoom(session);
		mode.leaveOnlineRoom();

		watcher.poll();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
	}

	@Test
	void whenTheLinkIsLostTheMenuShowsTheFailure() {
		menuOnTheConnectedScreen();
		mode.enterOnlineRoom(session);
		when(session.isLost()).thenReturn(true);

		watcher.poll();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_STATUS);
		assertThat(menu.progress()).isEqualTo(OnlineProgress.UNREACHABLE);
	}

	@Test
	void anUnreadableMessageAbandonsTheRoomInsteadOfBreakingTheLoop() {
		mode.enterOnlineRoom(session);
		doThrow(new IllegalStateException("bad")).when(session).drain();

		watcher.poll();

		assertThat(mode.onlineRoom()).isEmpty();
		verify(session).disconnect();
	}

	@Test
	void atTheLocalGameNothingHappens() {
		watcher.poll();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void itIsNotPlayingBeforeAnyOnlineGame() {
		assertThat(watcher.isPlaying()).isFalse();
	}

	@Test
	void itIsPlayingWhileTheOnlineGameIsPlayed() {
		mode.enterOnlineRoom(session);
		when(game.isPlaying()).thenReturn(true);

		assertThat(watcher.isPlaying()).isTrue();
	}
}
