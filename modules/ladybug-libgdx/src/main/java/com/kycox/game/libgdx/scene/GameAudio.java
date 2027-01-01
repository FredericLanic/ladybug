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

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.sound.SoundDurations;
import com.kycox.game.presentation.SoundRules;

/**
 * Décide, à chaque battement, quels sons couper et lesquels lancer. La sortie audio ne dit pas si un son
 * joue encore : sa fin est déduite de sa durée, à l'heure de la partie, arrêtée pendant les pauses.
 */
public final class GameAudio {
	private final SoundDurations durations;
	/** L'heure de fin de chaque son lancé. */
	private final Map<Sounds, Long> endNanos = new EnumMap<>(Sounds.class);
	private SoundOutput output = SoundOutput.silent();
	private MutePreference mute = MutePreference.forgetful();
	private LevelMusicLoop levelMusic;

	GameAudio(SoundDurations durations) {
		this.durations = durations;
		levelMusic = new LevelMusicLoop(output, durations);
	}

	/** Branche la sortie audio et le choix « muet » gardé, une fois la plate-forme prête. */
	public void connect(SoundOutput connected, MutePreference remembered) {
		output = connected;
		mute = remembered;
		levelMusic = new LevelMusicLoop(connected, durations);
	}

	boolean isMuted() {
		return mute.isMuted();
	}

	/** Coupe ou remet le son ; coupé, tout ce qui joue s'arrête aussitôt. */
	void toggleMuted() {
		mute.toggle();
		if (mute.isMuted()) {
			EnumSet.allOf(Sounds.class).forEach(this::stop);
		}
	}

	void play(List<Sounds> requested, long nowNanos) {
		if (mute.isMuted()) {
			return;
		}
		var orders = SoundRules.ordersFor(requested);
		orders.stopped().forEach(this::stop);
		orders.played().forEach(sound -> {
			if (isLevelMusic(sound)) {
				levelMusic.play(sound, orders.musicDucked());
			} else {
				start(sound, nowNanos);
			}
		});
	}

	void pause() {
		output.pause();
	}

	void resume() {
		output.resume();
	}

	/** Lance le son, sauf s'il joue déjà ; un départ manqué sera retenté au battement suivant. */
	private void start(Sounds sound, long nowNanos) {
		var end = endNanos.get(sound);
		if ((end == null || nowNanos - end >= 0) && output.play(sound)) {
			endNanos.put(sound, nowNanos + TimeUnit.MILLISECONDS.toNanos(durations.of(sound)));
		}
	}

	/** Ne coupe que ce qui a été lancé : la règle redemande l'arrêt des musiques à chaque battement. */
	private void stop(Sounds sound) {
		if (isLevelMusic(sound)) {
			levelMusic.stop(sound);
		} else if (endNanos.remove(sound) != null) {
			output.stop(sound);
		}
	}

	private static boolean isLevelMusic(Sounds sound) {
		return LevelMusic.of(sound).isPresent();
	}
}
