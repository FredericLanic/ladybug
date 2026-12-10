package com.kycox.game.engine.model;

import static com.kycox.game.tools.GameMainConstants.PACE;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.LongSupplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kycox.game.tools.timer.BeatPacer;

/**
 * Boucle du jeu, sans écran (étape W2a, pattern <b>Game Loop</b>, fiche
 * {@code doc/patterns/game-loop.md}).
 *
 * <p>Elle ne se réveille pas toute seule : celui qui l'héberge (le timer Swing,
 * demain l'exécuteur du serveur) appelle {@link #wakeUp()} assez souvent, et le
 * {@link BeatPacer} décide combien de battements jouer.
 *
 * <p><b>Un seul fil pour le jeu</b> : {@code wakeUp()} est toujours appelé par le
 * même fil. Un autre fil (un message arrivé du réseau) ne touche pas au modèle :
 * il dépose une commande avec {@link #submit(Runnable)}, que la boucle exécute
 * avant le battement suivant (pattern <b>Command</b>, file d'attente).
 */
public class GameLoop {
	/** Battements rattrapés au plus d'un coup après un retard (mise en veille…). */
	public static final int MAX_CATCH_UP = 5;

	private static final Logger logger = LoggerFactory.getLogger(GameLoop.class);

	private final GameModel gameModel;
	private final LongSupplier nanoClock;
	private final BeatPacer beatPacer = new BeatPacer(PACE, MAX_CATCH_UP);
	private final Queue<Runnable> commands = new ConcurrentLinkedQueue<>();

	public GameLoop(GameModel gameModel) {
		this(gameModel, System::nanoTime);
	}

	/**
	 * @param gameModel le modèle à faire battre
	 * @param nanoClock l'heure en nanosecondes ; un test donne la sienne
	 */
	public GameLoop(GameModel gameModel, LongSupplier nanoClock) {
		this.gameModel = gameModel;
		this.nanoClock = nanoClock;
	}

	/** Dépose une action à exécuter avant le prochain battement ; appelable depuis n'importe quel fil. */
	public void submit(Runnable command) {
		commands.add(command);
	}

	/** Un réveil : joue les battements dus à cette heure. */
	public void wakeUp() {
		var beats = beatPacer.beatsDue(nanoClock.getAsLong());
		for (var i = 0; i < beats; i++) {
			runCommands();
			gameModel.beat();
		}
	}

	/** Une commande qui échoue est notée et oubliée : elle n'arrête pas la partie des autres. */
	private void runCommands() {
		for (var command = commands.poll(); command != null; command = commands.poll()) {
			try {
				command.run();
			} catch (RuntimeException e) {
				logger.error("A command failed", e);
			}
		}
	}
}
