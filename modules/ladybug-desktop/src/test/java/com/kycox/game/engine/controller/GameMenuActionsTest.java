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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.menu.MenuSettings;
import com.kycox.game.online.OnlineConnector;
import com.kycox.game.protocol.GameSettings;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.function.Consumer;

/** Ce que les entrées du menu demandent au jeu. */
class GameMenuActionsTest {
	private final GameModel gameModel = mock(GameModel.class);
	private final LocalRoom localRoom = mock(LocalRoom.class);
	private final OnlineConnector connector = mock(OnlineConnector.class);
	private final GameMenuActions actions = new GameMenuActions(gameModel, localRoom, connector);

	@Test
	void soloStartsAloneWithTheChosenSettings() {
		actions.playSolo(new MenuSettings(true, 4, 2));

		var order = inOrder(gameModel);
		order.verify(gameModel).chooseSettings(true, 4, true);
		order.verify(gameModel).chooseLadybugCount(2);
		order.verify(gameModel).setMultiPlayers(false);
		order.verify(gameModel).startGame();
	}

	@Test
	void theLocalMultiplayerOpensTheLobbyWithTheChosenSettings() {
		actions.playLocalMultiplayer(new MenuSettings(false, 2, 1));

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

		assertThat(new MenuConfiguration()
		        .desktopMenu(actions, levelState, mock(com.kycox.game.body.LadybugsGroup.class)).settings().startLevel())
		        .isEqualTo(1);

		verify(levelState).lastLevel();
	}

	@Test
	void onlinePlayIsNotYetOpenedFromTheMenu() {
		assertThat(actions.isOnlineAvailable()).isFalse();
	}

	@Test
	@SuppressWarnings("unchecked")
	void creatingOnlineAsksForASessionWithTheChosenSettings() {
		var progress = mock(Consumer.class);
		var entered = ArgumentCaptor.forClass(Consumer.class);
		var session = mock(OnlineSession.class);

		actions.createOnline(new MenuSettings(true, 4, 1), progress);
		verify(connector).connect(entered.capture(), eq(progress));
		entered.getValue().accept(session);

		verify(session).createSession(1, new GameSettings(true, 4));
	}

	@Test
	@SuppressWarnings("unchecked")
	void joiningOnlineAsksForTheTypedSession() {
		var progress = mock(Consumer.class);
		var entered = ArgumentCaptor.forClass(Consumer.class);
		var session = mock(OnlineSession.class);

		actions.joinOnline("K3M9", progress);
		verify(connector).connect(entered.capture(), eq(progress));
		entered.getValue().accept(session);

		verify(session).joinSession("K3M9");
	}

	@Test
	void cancellingOnlineStopsTheConnection() {
		actions.cancelOnline();

		verify(connector).cancel();
	}
}
