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
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.input.PlayerInput;
import com.kycox.game.tools.GameMainConstants;
import java.util.Optional;

import org.junit.jupiter.api.Test;

/** Le poste traduit l'état du jeu en phase, et renvoie chaque ordre au jeu qui tourne dessus. */
class LocalControlTargetTest {
	private final GameModelForController model = mock(GameModelForController.class);
	private final PlayerInputs playerInputs = mock(PlayerInputs.class);
	private final LocalControlTarget target = new LocalControlTarget(model, playerInputs);

	@Test
	void theRoomIsReportedFirst() {
		when(model.isProgramLobby()).thenReturn(true);
		when(model.isProgramPresentation()).thenReturn(true);

		assertThat(target.phase()).isEqualTo(ControlPhase.ROOM);
	}

	@Test
	void theMenuIsThePresentationScreen() {
		when(model.isProgramPresentation()).thenReturn(true);

		assertThat(target.phase()).isEqualTo(ControlPhase.MENU);
	}

	@Test
	void aRunningGameIsReported() {
		when(model.isInGame()).thenReturn(true);

		assertThat(target.phase()).isEqualTo(ControlPhase.GAME);
	}

	@Test
	void theQuitQuestionIsReported() {
		when(model.isGameAskForceEndGame()).thenReturn(true);

		assertThat(target.phase()).isEqualTo(ControlPhase.QUIT_QUESTION);
	}

	@Test
	void anythingElseIsOther() {
		assertThat(target.phase()).isEqualTo(ControlPhase.OTHER);
	}

	@Test
	void theCommonOrdersGoToTheGame() {
		target.askToQuitGame();
		target.quitGame();
		target.continueGame();
		target.leaveRoom();

		verify(model).askForceEndGame();
		verify(model).forceStopGame();
		verify(model).setInGame();
		verify(model).leaveLobby();
	}

	@Test
	void theOrdersOfTheLocalGameGoToTheGame() {
		var localGame = target.localGame().orElseThrow();

		localGame.togglePause();
		localGame.pauseGame();
		localGame.resumeGame();
		localGame.toggleGhostCamouflage();
		localGame.toggleLitLamp();

		verify(model).setGameInPause();
		verify(model).pauseGame();
		verify(model).resumeGame();
		verify(model).manageGhostCamouflage();
		verify(model).changeLitLampMode();
	}

	@Test
	void aMoveGoesToTheInputOfTheCharacterThatTheDeviceDrives() {
		var input = mock(PlayerInput.class);
		when(playerInputs.of(InputSource.KEYBOARD_ZQSD)).thenReturn(Optional.of(input));

		target.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);

		verify(input).request(GameMainConstants.POINT_UP, InputSource.KEYBOARD_ZQSD);
	}

	@Test
	void aMoveFromADeviceThatDrivesNobodyIsIgnored() {
		when(playerInputs.of(InputSource.XBOX_PAD_3)).thenReturn(Optional.empty());

		target.move(InputSource.XBOX_PAD_3, GameMainConstants.POINT_UP);

		verify(playerInputs).of(InputSource.XBOX_PAD_3);
		verifyNoMoreInteractions(playerInputs);
	}
}
