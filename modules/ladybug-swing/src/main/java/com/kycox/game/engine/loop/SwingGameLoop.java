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

import javax.swing.Timer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kycox.game.engine.controller.OnlinePolling;
import com.kycox.game.engine.controller.PadPolling;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.tools.timer.BeatPacer;

/**
 * La boucle du jeu avec l'interface Swing (étapes 4.1 et W2a).
 *
 * <p>Un timer Swing réveille la {@link GameLoop} deux fois par battement ; c'est
 * elle qui décide combien de battements jouer. Ils sont joués sur le fil Swing,
 * celui qui dessine : le modèle n'est jamais modifié pendant un dessin.
 *
 * <p>Pendant une partie du serveur, le jeu local ne bat plus : le serveur donne les images. Les
 * manettes restent lues une fois par battement, au même rythme.
 *
 * <p>Composant de l'interface ({@link GuiComponent}) : il n'existe pas dans les
 * tests, qui restent maîtres du temps.
 */
@GuiComponent
public class SwingGameLoop {
	private static final Logger logger = LoggerFactory.getLogger(SwingGameLoop.class);

	private final GameLoop gameLoop;
	private final PadPolling pads;
	private final OnlinePolling online;
	/** Le rythme des manettes pendant une partie du serveur, où le jeu local ne bat pas. */
	private final BeatPacer onlineBeats = new BeatPacer(PACE, GameLoop.MAX_CATCH_UP);
	private final Timer timer = new Timer(PACE / 2, event -> wakeUp());

	/**
	 * @param gameModel le modèle à faire battre
	 * @param pads      lus avant chaque battement, comme à chaque battement du jeu local
	 * @param online    le serveur, lu à chaque réveil du timer, sur ce même fil
	 */
	public SwingGameLoop(GameModel gameModel, PadPolling pads, OnlinePolling online) {
		this.gameLoop = new GameLoop(gameModel, pads::poll);
		this.pads = pads;
		this.online = online;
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
		online.poll();
		if (online.isPlaying()) {
			readPadsAtEachBeat();
		} else {
			gameLoop.wakeUp();
		}
	}

	private void readPadsAtEachBeat() {
		var beatsDue = onlineBeats.beatsDue(System.nanoTime());
		for (var beat = 0; beat < beatsDue; beat++) {
			pads.poll();
		}
	}
}
