package com.kycox.game.engine.loop;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

import com.kycox.game.engine.model.GameModel;

/**
 * Le timer Swing réveille la boucle du jeu (étapes 4.1 et W2a) ; le rythme est
 * vérifié par {@code GameLoopTest}, dans le cœur.
 */
class SwingGameLoopTest {
	private final GameModel gameModel = mock(GameModel.class);
	private final SwingGameLoop loop = new SwingGameLoop(gameModel);

	@Test
	void creatingTheLoopDoesNotBeat() {
		verify(gameModel, never()).beat();
	}

	@Test
	void theStartedTimerMakesTheModelBeat() {
		loop.start();

		verify(gameModel, timeout(2000).atLeastOnce()).beat();
		loop.stop();
	}
}
