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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.menu.MenuSettings;
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.online.OnlineConnector;
import com.kycox.game.protocol.GameSettings;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.function.Consumer;

/** Ce que les entrées du menu demandent au jeu. */
class GameMenuActionsTest {
	private final GameModel gameModel = mock(GameModel.class);
	private final LocalRoom localRoom = mock(LocalRoom.class);
	private final OnlineConnector connector = mock(OnlineConnector.class);
	private final ClientMode mode = mock(ClientMode.class);
	private final GameMenuActions actions = new GameMenuActions(gameModel, localRoom, connector, mode);

	@Test
	void soloStartsWithASingleLadybugAndTheChosenSettings() {
		actions.playSolo(new MenuSettings(true, 4));

		var order = inOrder(gameModel);
		order.verify(gameModel).chooseSettings(true, 4, true);
		order.verify(gameModel).chooseLadybugCount(1);
		order.verify(gameModel).setMultiPlayers(false);
		order.verify(gameModel).startGame();
	}

	@Test
	void theLocalMultiplayerOpensTheLobbyWithTheChosenSettings() {
		actions.playLocalMultiplayer(new MenuSettings(false, 2));

		var order = inOrder(gameModel, localRoom);
		order.verify(gameModel).chooseSettings(false, 2, false);
		order.verify(gameModel).openLobby();
		order.verify(localRoom).reopen();
	}

	@Test
	void quittingLeavesTheProgram() {
		actions.quit();

		verify(gameModel).programForceExit();
	}

	@Test
	void theMenuKnowsTheLastLevelOfTheGame() {
		var levelState = mock(LevelState.class);
		when(levelState.lastLevel()).thenReturn(30);

		assertThat(new MenuConfiguration().desktopMenu(actions, levelState).settings().startLevel()).isEqualTo(1);

		verify(levelState).lastLevel();
	}

	@Test
	void onlinePlayIsOpenedFromTheMenu() {
		assertThat(actions.isOnlineAvailable()).isTrue();
	}

	@Test
	@SuppressWarnings("unchecked")
	void creatingOnlineAsksForASessionOfTheChosenSizeAndSettings() {
		var progress = mock(Consumer.class);
		var entered = ArgumentCaptor.forClass(Consumer.class);
		var session = mock(OnlineSession.class);

		actions.createOnline(new MenuSettings(true, 4), 3, 2, progress);
		verify(connector).connect(entered.capture(), any());
		entered.getValue().accept(session);

		verify(session).createSession(3, new GameSettings(true, 4));
	}

	@Test
	@SuppressWarnings("unchecked")
	void joiningOnlineAsksForTheTypedSession() {
		var progress = mock(Consumer.class);
		var entered = ArgumentCaptor.forClass(Consumer.class);
		var session = mock(OnlineSession.class);

		actions.joinOnline("K3M9", progress);
		verify(connector).connect(entered.capture(), any());
		entered.getValue().accept(session);

		verify(session).joinSession("K3M9");
	}

	@Test
	@SuppressWarnings("unchecked")
	void onceConnectedThePostEntersTheRoomAndTheMenuIsTold() {
		var menuProgress = mock(Consumer.class);
		var progress = ArgumentCaptor.forClass(Consumer.class);
		var session = mock(OnlineSession.class);
		when(connector.session()).thenReturn(Optional.of(session));
		actions.joinOnline("K3M9", menuProgress);
		verify(connector).connect(any(), progress.capture());

		progress.getValue().accept(OnlineProgress.CONNECTED);

		var order = inOrder(mode, menuProgress);
		order.verify(mode).enterOnlineRoom(session);
		order.verify(menuProgress).accept(OnlineProgress.CONNECTED);
	}

	@Test
	@SuppressWarnings("unchecked")
	void aFailureDoesNotEnterTheRoom() {
		var menuProgress = mock(Consumer.class);
		var progress = ArgumentCaptor.forClass(Consumer.class);
		actions.createOnline(new MenuSettings(false, 1), 2, 1, menuProgress);
		verify(connector).connect(any(), progress.capture());

		progress.getValue().accept(OnlineProgress.UNREACHABLE);

		verify(mode, never()).enterOnlineRoom(any());
		verify(menuProgress).accept(OnlineProgress.UNREACHABLE);
	}

	@Test
	@SuppressWarnings("unchecked")
	void aConnectionCancelledBeforeTheAnswerEntersNothing() {
		var progress = ArgumentCaptor.forClass(Consumer.class);
		when(connector.session()).thenReturn(Optional.empty());
		actions.createOnline(new MenuSettings(false, 1), 2, 1, mock(Consumer.class));
		verify(connector).connect(any(), progress.capture());

		progress.getValue().accept(OnlineProgress.CONNECTED);

		verify(mode, never()).enterOnlineRoom(any());
	}

	@Test
	void cancellingOnlineStopsTheConnection() {
		actions.cancelOnline();

		verify(connector).cancel();
	}

	@Test
	@SuppressWarnings("unchecked")
	void onceTheSessionIsCreatedTheLadybugsAreAskedFor() {
		var progress = ArgumentCaptor.forClass(Consumer.class);
		var session = mock(OnlineSession.class);
		when(connector.session()).thenReturn(Optional.of(session));
		actions.createOnline(new MenuSettings(false, 1), 2, 3, mock(Consumer.class));
		verify(connector).connect(any(), progress.capture());

		progress.getValue().accept(OnlineProgress.CONNECTED);

		verify(session).chooseLadybugCount(3);
		verify(mode).enterOnlineRoom(session);
	}

	@Test
	void leavingTheLocalRoomReturnsToTheMenu() {
		when(mode.onlineRoom()).thenReturn(Optional.empty());

		actions.leaveRoom();

		verify(gameModel).leaveLobby();
	}

	@Test
	void leavingTheOnlineRoomQuitsTheSession() {
		var room = mock(OnlineRoom.class);
		when(mode.onlineRoom()).thenReturn(Optional.of(room));

		actions.leaveRoom();

		var order = inOrder(mode);
		order.verify(mode).leaveOnlineRoom();
		order.verify(mode).takeClosure();
		verify(gameModel, never()).leaveLobby();
	}
}
