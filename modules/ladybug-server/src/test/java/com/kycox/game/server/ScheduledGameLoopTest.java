package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.engine.model.GameLoop;

/** La boucle réveillée par un exécuteur (étape W2b). */
class ScheduledGameLoopTest {
	private final GameLoop gameLoop = mock(GameLoop.class);
	private final ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
	private final ScheduledGameLoop loop = new ScheduledGameLoop(gameLoop, executor);

	@Test
	void theLoopIsWokenTwicePerBeat() {
		loop.start();

		var task = ArgumentCaptor.forClass(Runnable.class);
		verify(executor).scheduleAtFixedRate(task.capture(), eq(0L), eq(20L), eq(TimeUnit.MILLISECONDS));
		task.getValue().run();
		verify(gameLoop).wakeUp();
	}

	@Test
	void aFailingBeatDoesNotCancelTheNextOnes() {
		doThrow(new IllegalStateException("broken beat")).when(gameLoop).wakeUp();
		loop.start();
		var task = ArgumentCaptor.forClass(Runnable.class);
		verify(executor).scheduleAtFixedRate(task.capture(), eq(0L), eq(20L), any());

		assertThatCode(task.getValue()::run).doesNotThrowAnyException();
	}

	@Test
	void stoppingShutsTheExecutorDown() {
		loop.stop();

		verify(executor).shutdownNow();
	}

	@Test
	void aRealExecutorReallyWakesTheLoop() {
		var real = new ScheduledGameLoop(gameLoop, Executors.newSingleThreadScheduledExecutor());

		real.start();

		verify(gameLoop, timeout(2000).atLeast(2)).wakeUp();
		real.stop();
	}
}
