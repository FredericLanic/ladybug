package com.kycox.game.engine.loop;

import static com.kycox.game.tools.GameMainConstants.PACE;

import javax.swing.Timer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kycox.game.engine.controller.PadPolling;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.launcher.GuiComponent;

/**
 * La boucle du jeu avec l'interface Swing (étapes 4.1 et W2a).
 *
 * <p>Un timer Swing réveille la {@link GameLoop} deux fois par battement ; c'est
 * elle qui décide combien de battements jouer. Ils sont joués sur le fil Swing,
 * celui qui dessine : le modèle n'est jamais modifié pendant un dessin.
 *
 * <p>Composant de l'interface ({@link GuiComponent}) : il n'existe pas dans les
 * tests, qui restent maîtres du temps.
 */
@GuiComponent
public class SwingGameLoop {
	private static final Logger logger = LoggerFactory.getLogger(SwingGameLoop.class);

	private final GameLoop gameLoop;
	private final Timer timer = new Timer(PACE / 2, event -> wakeUp());

	/**
	 * @param gameModel le modèle à faire battre
	 * @param pads      lus avant chaque battement, comme à chaque battement du jeu local
	 */
	public SwingGameLoop(GameModel gameModel, PadPolling pads) {
		this.gameLoop = new GameLoop(gameModel, pads::poll);
	}

	/** Démarre la boucle (appelé une fois la fenêtre affichée). */
	public void start() {
		logger.info("Game loop started: one beat every {} ms", PACE);
		timer.start();
	}

	/** Arrête le timer (les tests). */
	void stop() {
		timer.stop();
	}

	/** Un réveil du timer. */
	void wakeUp() {
		gameLoop.wakeUp();
	}
}
