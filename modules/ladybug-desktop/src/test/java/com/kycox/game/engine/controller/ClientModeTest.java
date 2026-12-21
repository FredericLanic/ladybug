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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.protocol.NoticeCode;
import com.kycox.game.protocol.ServerMessage;

import org.junit.jupiter.api.Test;

/** Le poste est au jeu local ou dans la salle d'un serveur ; la salle se ferme quand on la quitte ou que la liaison casse. */
class ClientModeTest {
	private final OnlineGame game = mock(OnlineGame.class);
	private final ClientMode mode = new ClientMode(opened -> game);
	private final OnlineSession session = mock(OnlineSession.class);

	@Test
	void theStartingModeIsTheLocalGame() {
		assertThat(mode.onlineRoom()).isEmpty();
		assertThat(mode.takeClosure()).isEmpty();
	}

	@Test
	void refreshingTheLocalGameDoesNothing() {
		mode.refresh();

		assertThat(mode.takeClosure()).isEmpty();
	}

	@Test
	void enteringARoomMakesItTheMode() {
		mode.enterOnlineRoom(session);

		assertThat(mode.onlineRoom()).isPresent();
	}

	@Test
	void refreshingReadsTheServer() {
		mode.enterOnlineRoom(session);

		mode.refresh();

		verify(session).drain();
		assertThat(mode.onlineRoom()).isPresent();
	}

	@Test
	void aCutLinkClosesTheRoomAsLost() {
		mode.enterOnlineRoom(session);
		when(session.isLost()).thenReturn(true);

		mode.refresh();

		assertThat(mode.onlineRoom()).isEmpty();
		verify(session).disconnect();
		assertThat(mode.takeClosure()).contains(ClientMode.Closure.LOST);
	}

	@Test
	void leavingClosesTheRoomAsLeftAndTellsTheServer() {
		mode.enterOnlineRoom(session);

		mode.leaveOnlineRoom();

		verify(session).leave();
		assertThat(mode.onlineRoom()).isEmpty();
		assertThat(mode.takeClosure()).contains(ClientMode.Closure.LEFT);
	}

	@Test
	void abandoningARoomClosesItAsLostAndCutsTheLink() {
		mode.enterOnlineRoom(session);

		mode.abandonOnlineRoom();

		assertThat(mode.onlineRoom()).isEmpty();
		verify(session).disconnect();
		assertThat(mode.takeClosure()).contains(ClientMode.Closure.LOST);
	}

	@Test
	void leavingWithoutARoomDoesNothing() {
		mode.leaveOnlineRoom();

		assertThat(mode.takeClosure()).isEmpty();
	}

	@Test
	void aRoomLeftByItsOwnCommandIsClosedAtTheNextRefresh() {
		mode.enterOnlineRoom(session);
		mode.onlineRoom().orElseThrow().quit();

		mode.refresh();

		assertThat(mode.takeClosure()).contains(ClientMode.Closure.LEFT);
	}

	@Test
	void theClosureIsTakenOnlyOnce() {
		mode.enterOnlineRoom(session);
		mode.leaveOnlineRoom();
		mode.takeClosure();

		assertThat(mode.takeClosure()).isEmpty();
	}

	@Test
	void enteringAgainForgetsThePreviousClosure() {
		mode.enterOnlineRoom(session);
		mode.leaveOnlineRoom();

		mode.enterOnlineRoom(session);

		assertThat(mode.takeClosure()).isEmpty();
	}

	@Test
	void atTheLocalGameThereIsNoOnlineGame() {
		assertThat(mode.onlineGame()).isEmpty();
		assertThat(mode.inOnlineGame()).isFalse();
	}

	@Test
	void theRoomIsNotYetAGame() {
		mode.enterOnlineRoom(session);

		assertThat(mode.onlineGame()).contains(game);
		assertThat(mode.inOnlineGame()).isFalse();
	}

	@Test
	void theGameIsOnceItsFirstFrameIsShown() {
		mode.enterOnlineRoom(session);
		when(game.isPlaying()).thenReturn(true);

		assertThat(mode.inOnlineGame()).isTrue();
	}

	@Test
	void refreshingGivesWhatTheServerSaidToTheGameThenLetsItBeat() {
		var message = new ServerMessage.Notice(NoticeCode.GHOST_RETURNED);
		when(session.drain()).thenReturn(List.of(message));
		mode.enterOnlineRoom(session);

		mode.refresh();

		var order = inOrder(game);
		order.verify(game).receive(List.of(message));
		order.verify(game).beat();
	}

	@Test
	void closingTheRoomEndsTheGameToo() {
		mode.enterOnlineRoom(session);
		when(game.isPlaying()).thenReturn(true);

		mode.leaveOnlineRoom();

		assertThat(mode.onlineGame()).isEmpty();
		assertThat(mode.inOnlineGame()).isFalse();
	}

	@Test
	void refreshingTheLocalGameDoesNotTouchAnyOnlineGame() {
		mode.refresh();

		verifyNoInteractions(game);
	}
}
