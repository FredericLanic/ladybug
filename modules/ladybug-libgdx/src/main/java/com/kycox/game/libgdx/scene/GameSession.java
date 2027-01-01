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
package com.kycox.game.libgdx.scene;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import com.kycox.game.assembly.AssembledGame;
import com.kycox.game.assembly.AssemblySettings;
import com.kycox.game.assembly.GameAssembly;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.sound.WavSoundDurations;
import com.kycox.game.input.InputSource;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.Position;

/** La partie solo de ce poste : la boucle, les ordres du joueur et la scène à dessiner. */
public final class GameSession {
	private static final int FIRST_LEVEL = 1;

	private final LongSupplier systemClock;
	private final AssembledGame game;
	private final GameLoop loop;
	private final Motion motion = new Motion();
	private final Poses poses = new Poses();
	private final SceneBuilder sceneBuilder;
	private final GameAudio audio = new GameAudio(new CachedSoundDurations(new WavSoundDurations()));
	private final TouchPad touchPad;
	private final LifeLostBuzz lifeLost = new LifeLostBuzz();
	/** La première partie attend que le jeu ait préparé les vies : il le fait à ses premiers battements. */
	private boolean firstGameStarted;
	/** L'heure du poste au début de la pause en cours ; {@code null} hors pause. */
	private Long pausedSince;
	/** La durée des pauses passées, que l'horloge de la partie ne compte pas. */
	private long pausedNanos;

	/**
	 * @param saveDirectory    dossier du niveau sauvegardé
	 * @param workingDirectory dossier dont le sous-dossier {@code levels} passe avant les niveaux livrés
	 * @param nanoClock        l'heure en nanosecondes ; un test donne la sienne
	 */
	public GameSession(Path saveDirectory, Path workingDirectory, LadybugMessagesBundle messages,
	        LongSupplier nanoClock) {
		this.systemClock = nanoClock;
		this.sceneBuilder = new SceneBuilder(messages);
		this.touchPad = new TouchPad(audio, this::isPaused, this::togglePause);
		this.game = GameAssembly.assemble(new AssemblySettings(saveDirectory, workingDirectory, messages,
		        (model, snapshot) -> receive(snapshot)));
		this.loop = new GameLoop(game.model(), this::gameTime);
	}

	/** Joue les battements dus. La première partie attend, comme les suivantes, que le joueur la demande. */
	public void update() {
		if (isPaused()) {
			return;
		}
		loop.wakeUp();
	}

	/** Vrai de la première partie lancée jusqu'au retour à l'écran d'attente. */
	public boolean isPlaying() {
		return firstGameStarted && !game.model().isProgramPresentation();
	}

	/** Fige toute la partie, décompte et agonie compris ; sans effet hors d'une partie. */
	public void pause() {
		if (isPlaying() && !isPaused()) {
			pausedSince = systemClock.getAsLong();
			audio.pause();
		}
	}

	/** Reprend là où la partie s'était arrêtée, sans rattraper le temps passé. */
	public void resume() {
		if (isPaused()) {
			pausedNanos += systemClock.getAsLong() - pausedSince;
			pausedSince = null;
			audio.resume();
		}
	}

	/** « Oui, continuons » : reprend une partie en pause, ou en lance une quand la précédente est finie. */
	public void confirm() {
		if (isPaused()) {
			resume();
		} else {
			restart();
		}
	}

	private void togglePause() {
		if (isPaused()) {
			resume();
		} else {
			pause();
		}
	}

	public boolean isPaused() {
		return pausedSince != null;
	}

	/** La direction demandée par cet appareil ; valable jusqu'à la suivante. */
	public void turn(Position direction, InputSource source) {
		game.inputs().of(source).ifPresent(input -> input.request(direction, source));
	}

	/** Les sons de la partie, muets tant qu'aucune sortie audio n'est branchée. */
	public GameAudio audio() {
		return audio;
	}

	/** Branche la vibration, une fois la plate-forme prête. */
	public void vibrateWith(Vibration vibration) {
		lifeLost.vibrateWith(vibration);
	}

	/** La place des commandes au doigt. */
	public TouchPad touchPad() {
		return touchPad;
	}

	/** Une nouvelle partie, seulement quand la précédente est finie. */
	public void restart() {
		if (game.model().isProgramPresentation()) {
			startSolo();
		}
	}

	/** Ce qu'il y a à dessiner maintenant ; {@link #update()} a été appelée au moins une fois. */
	public Scene scene() {
		var now = gameTime();
		var animation = poses.at(motion.target().ladybugs(), TimeUnit.NANOSECONDS.toMillis(now));
		var scene = sceneBuilder.build(motion, animation, now);
		if (isPaused()) {
			return sceneBuilder.paused(scene);
		}
		return isBeforeTheFirstGame() ? sceneBuilder.welcome(scene) : scene;
	}

	private boolean isBeforeTheFirstGame() {
		return !firstGameStarted && game.model().isProgramPresentation();
	}

	/** L'heure de la partie : celle du poste, arrêtée pendant les pauses. */
	private long gameTime() {
		var now = pausedSince != null ? pausedSince : systemClock.getAsLong();
		return now - pausedNanos;
	}

	private void receive(GameSnapshot snapshot) {
		var due = loop.lastBeatDueNanos();
		motion.receive(snapshot, due);
		poses.receive(snapshot.ladybugs(), TimeUnit.NANOSECONDS.toMillis(due));
		// à chaque battement, pas à chaque image : un rattrapage ne doit perdre aucun son
		audio.play(snapshot.sounds(), gameTime());
		lifeLost.receive(snapshot.sounds());
	}

	private void startSolo() {
		var model = game.model();
		model.chooseSettings(false, FIRST_LEVEL, true);
		model.chooseLadybugCount(1);
		model.setMultiPlayers(false);
		model.startGame();
		firstGameStarted = true;
	}
}
