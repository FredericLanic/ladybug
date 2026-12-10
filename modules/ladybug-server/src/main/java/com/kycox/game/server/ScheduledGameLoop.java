package com.kycox.game.server;

import static com.kycox.game.tools.GameMainConstants.PACE;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kycox.game.engine.model.GameLoop;

/**
 * La boucle du jeu côté serveur (étape W2b) : un exécuteur à un seul fil réveille
 * la {@link GameLoop} deux fois par battement, comme le timer Swing au bureau. Ce
 * fil est le « fil du jeu » : lui seul touche au modèle.
 */
public class ScheduledGameLoop {
	private static final Logger logger = LoggerFactory.getLogger(ScheduledGameLoop.class);

	private final GameLoop gameLoop;
	private final ScheduledExecutorService executor;

	public ScheduledGameLoop(GameLoop gameLoop, ScheduledExecutorService executor) {
		this.gameLoop = gameLoop;
		this.executor = executor;
	}

	public void start() {
		logger.info("Game loop started: one beat every {} ms", PACE);
		executor.scheduleAtFixedRate(this::wakeUp, 0, PACE / 2, TimeUnit.MILLISECONDS);
	}

	public void stop() {
		executor.shutdownNow();
	}

	/**
	 * Un réveil. Une erreur est notée puis oubliée : sortie d'une tâche de
	 * l'exécuteur, elle annulerait sans un mot tous les réveils suivants, et la
	 * partie resterait figée.
	 */
	private void wakeUp() {
		try {
			gameLoop.wakeUp();
		} catch (RuntimeException e) {
			logger.error("A beat failed", e);
		}
	}
}
