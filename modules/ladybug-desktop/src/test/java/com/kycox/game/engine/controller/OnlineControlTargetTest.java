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
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.input.InputSource;
import com.kycox.game.tools.GameMainConstants;

/** Les ordres d'un poste en ligne : la salle d'abord, puis la partie du serveur. */
class OnlineControlTargetTest {
	private final OnlineGame game = mock(OnlineGame.class);
	private final OnlineSession session = mock(OnlineSession.class);
	private final ClientMode mode = new ClientMode(opened -> game);
	private final OnlineControlTarget target = new OnlineControlTarget(mode);

	@Test
	void beforeTheGameStartsThePhaseIsTheRoom() {
		mode.enterOnlineRoom(session);
		when(game.isPlaying()).thenReturn(false);

		assertThat(target.phase()).isEqualTo(ControlPhase.ROOM);
	}

	@Test
	void duringTheGameThePhaseIsTheGame() {
		mode.enterOnlineRoom(session);
		when(game.isPlaying()).thenReturn(true);

		assertThat(target.phase()).isEqualTo(ControlPhase.GAME);
	}

	@Test
	void whileTheQuestionIsAskedThePhaseIsTheQuitQuestion() {
		mode.enterOnlineRoom(session);
		when(game.isPlaying()).thenReturn(true);
		when(game.isQuitAsked()).thenReturn(true);

		assertThat(target.phase()).isEqualTo(ControlPhase.QUIT_QUESTION);
	}

	@Test
	void theQuestionAndItsAnswersGoToTheGame() {
		mode.enterOnlineRoom(session);

		target.askToQuitGame();
		target.continueGame();

		verify(game).askToQuit();
		verify(game).continuePlaying();
	}

	@Test
	void aMoveGoesToTheGame() {
		mode.enterOnlineRoom(session);

		target.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);

		verify(game).move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);
	}

	@Test
	void outsideASessionTheOrdersAreIgnored() {
		target.askToQuitGame();
		target.continueGame();
		target.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);

		assertThat(mode.onlineRoom()).isEmpty();
	}

	@Test
	void theOrdersOfTheLocalGameDoNotExistOnline() {
		mode.enterOnlineRoom(session);

		assertThat(target.localGame()).isEmpty();
	}
}
