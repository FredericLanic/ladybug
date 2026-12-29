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
package com.kycox.game.engine.loop;

import static com.kycox.game.tools.GameMainConstants.PACE;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import com.kycox.game.engine.controller.OnlinePolling;
import com.kycox.game.engine.controller.PadPolling;
import com.kycox.game.engine.model.GameModel;

/**
 * Le timer Swing réveille la boucle du jeu (étapes 4.1 et W2a) ; le rythme est
 * vérifié par {@code GameLoopTest}, dans le cœur.
 */
class SwingGameLoopTest {
	private final GameModel gameModel = mock(GameModel.class);
	private final PadPolling pads = mock(PadPolling.class);
	private final OnlinePolling online = mock(OnlinePolling.class);
	private final SwingGameLoop loop = new SwingGameLoop(gameModel, pads, online);

	@Test
	void creatingTheLoopDoesNotBeat() {
		verify(gameModel, never()).beat();
	}

	@Test
	void creatingTheLoopDoesNotReadThePads() {
		verify(pads, never()).poll();
	}

	@Test
	void theServerIsReadAtEveryWakeUp() {
		loop.wakeUp();
		loop.wakeUp();

		verify(online, times(2)).poll();
	}

	@Test
	void thePadsAreReadBeforeTheBeat() {
		var order = inOrder(pads, gameModel);

		loop.wakeUp();

		order.verify(pads).poll();
		order.verify(gameModel).beat();
	}

	@Test
	void theStartedTimerMakesTheModelBeat() {
		loop.start();

		verify(gameModel, timeout(2000).atLeastOnce()).beat();
		loop.stop();
	}

	/** L'arrêt se fait sur le fil Swing : aucun réveil n'est alors en cours. */
	@Test
	void theStoppedTimerNoLongerWakesUp() throws Exception {
		loop.start();
		verify(online, timeout(2000).atLeastOnce()).poll();

		SwingUtilities.invokeAndWait(loop::stop);
		clearInvocations(online);

		verify(online, after(5 * PACE).never()).poll();
	}

	@Test
	void duringAnOnlineGameTheLocalGameDoesNotBeat() {
		when(online.isPlaying()).thenReturn(true);

		loop.wakeUp();

		verify(gameModel, never()).beat();
	}

	@Test
	void duringAnOnlineGameThePadsAreReadOncePerBeatNotOncePerWakeUp() {
		when(online.isPlaying()).thenReturn(true);

		loop.wakeUp();
		loop.wakeUp();

		verify(pads, times(1)).poll();
	}

	@Test
	void whenTheOnlineGameEndsTheLocalGameBeatsAgain() {
		when(online.isPlaying()).thenReturn(true, false);

		loop.wakeUp();
		loop.wakeUp();

		verify(gameModel).beat();
	}
}
