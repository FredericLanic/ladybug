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

import com.kycox.game.client.OnlineSession;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.PlayerInputs;

import org.junit.jupiter.api.Test;

/** Les ordres vont au jeu du poste ou à la session en ligne, selon le mode. */
class ModeControlTargetTest {
	private final ClientMode mode = new ClientMode(session -> mock(OnlineGame.class));
	private final GameModelForController model = mock(GameModelForController.class);
	private final OnlineSession session = mock(OnlineSession.class);
	private final ModeControlTarget target = new ModeControlTarget(mode, new LocalControlTarget(model, mock(PlayerInputs.class)));

	@Test
	void atTheLocalGameThePhaseIsTheLocalOne() {
		assertThat(target.phase()).isEqualTo(ControlPhase.OTHER);
	}

	@Test
	void atTheLocalGameAskingToQuitGoesToTheModel() {
		target.askToQuitGame();

		verify(model).askForceEndGame();
	}

	@Test
	void atTheLocalGameQuittingGoesToTheModel() {
		target.quitGame();

		verify(model).forceStopGame();
	}

	@Test
	void atTheLocalGameContinuingGoesToTheModel() {
		target.continueGame();

		verify(model).setInGame();
	}

	@Test
	void atTheLocalGamePausingGoesToTheModel() {
		target.localGame().orElseThrow().togglePause();
		target.localGame().orElseThrow().pauseGame();

		verify(model).setGameInPause();
		verify(model).pauseGame();
	}

	@Test
	void atTheLocalGameResumingGoesToTheModel() {
		target.localGame().orElseThrow().resumeGame();

		verify(model).resumeGame();
	}

	@Test
	void atTheLocalGameLeavingTheRoomGoesToTheModel() {
		target.leaveRoom();

		verify(model).leaveLobby();
	}

	@Test
	void atTheLocalGameTheGhostCamouflageGoesToTheModel() {
		target.localGame().orElseThrow().toggleGhostCamouflage();

		verify(model).manageGhostCamouflage();
	}

	@Test
	void atTheLocalGameTheLampGoesToTheModel() {
		target.localGame().orElseThrow().toggleLitLamp();

		verify(model).changeLitLampMode();
	}

	@Test
	void inAnOnlineRoomThePhaseIsTheRoomWhateverTheLocalGameSays() {
		mode.enterOnlineRoom(session);

		assertThat(target.phase()).isEqualTo(ControlPhase.ROOM);
	}

	@Test
	void inAnOnlineRoomLeavingQuitsTheSession() {
		mode.enterOnlineRoom(session);

		target.leaveRoom();

		verify(session).leave();
		assertThat(mode.onlineRoom()).isEmpty();
	}

	@Test
	void inAnOnlineRoomTheGameOrdersTouchNothingLocal() {
		mode.enterOnlineRoom(session);

		target.askToQuitGame();
		target.continueGame();

		verifyNoInteractions(model);
		assertThat(target.localGame()).isEmpty();
		assertThat(mode.onlineRoom()).isPresent();
	}

	@Test
	void inAnOnlineRoomQuittingTheGameLeavesTheSessionAndTouchesNothingLocal() {
		mode.enterOnlineRoom(session);

		target.quitGame();

		verify(session).leave();
		assertThat(mode.onlineRoom()).isEmpty();
		verifyNoInteractions(model);
	}
}
