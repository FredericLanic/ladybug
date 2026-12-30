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
package com.kycox.game.engine.model;

import static com.kycox.game.tools.GameMainConstants.PACE;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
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

	private static final long BEAT_NANOS = TimeUnit.MILLISECONDS.toNanos(PACE);

	private final GameModel gameModel;
	private final LongSupplier nanoClock;
	private final BeatPacer beatPacer = new BeatPacer(PACE, MAX_CATCH_UP);
	private final Queue<Runnable> commands = new ConcurrentLinkedQueue<>();
	private final Runnable beforeEachBeat;
	private long lastBeatDueNanos;

	public GameLoop(GameModel gameModel) {
		this(gameModel, System::nanoTime);
	}

	/**
	 * @param gameModel le modèle à faire battre
	 * @param nanoClock l'heure en nanosecondes ; un test donne la sienne
	 */
	public GameLoop(GameModel gameModel, LongSupplier nanoClock) {
		this(gameModel, nanoClock, () -> {
		});
	}

	/**
	 * @param gameModel      le modèle à faire battre
	 * @param nanoClock      l'heure en nanosecondes ; un test donne la sienne
	 * @param beforeEachBeat ce que l'hôte fait avant chaque battement, y compris ceux rattrapés (le bureau
	 *                       y lit les manettes)
	 */
	public GameLoop(GameModel gameModel, LongSupplier nanoClock, Runnable beforeEachBeat) {
		this.gameModel = gameModel;
		this.nanoClock = nanoClock;
		this.beforeEachBeat = beforeEachBeat;
	}

	/** Une boucle dont l'hôte agit avant chaque battement, à l'heure du système. */
	public GameLoop(GameModel gameModel, Runnable beforeEachBeat) {
		this(gameModel, System::nanoTime, beforeEachBeat);
	}

	/** Dépose une action à exécuter avant le prochain battement ; appelable depuis n'importe quel fil. */
	public void submit(Runnable command) {
		commands.add(command);
	}

	/** Un réveil : joue les battements dus à cette heure. */
	public void wakeUp() {
		var beats = beatPacer.beatsDue(nanoClock.getAsLong());
		for (var i = 0; i < beats; i++) {
			lastBeatDueNanos = beatPacer.lastDueNanos() - (beats - 1 - i) * BEAT_NANOS;
			beforeEachBeat.run();
			runCommands();
			gameModel.beat();
		}
	}

	/**
	 * L'heure à laquelle le battement en cours, ou le dernier joué, était prévu, à l'horloge de la
	 * boucle : un écran qui fait glisser les personnages part de là, et non de
	 * l'heure, irrégulière, du réveil. Vaut 0 avant le premier réveil.
	 */
	public long lastBeatDueNanos() {
		return lastBeatDueNanos;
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
