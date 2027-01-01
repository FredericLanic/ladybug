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

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.sound.SoundDurations;
import com.kycox.game.presentation.MusicResume;

/** La musique du niveau, en boucle : une seule vitesse à la fois, qui reprend là où on s'était arrêté. */
final class LevelMusicLoop {
	/** Le volume quand la musique doit se faire discrète : 6 dB de moins. */
	private static final float DUCKED_VOLUME = 0.5f;

	private final SoundOutput output;
	private final SoundDurations durations;
	private final MusicResume resume = new MusicResume();
	/** La vitesse en cours ; {@code null} quand la musique se tait. */
	private Sounds playing;

	LevelMusicLoop(SoundOutput output, SoundDurations durations) {
		this.output = output;
		this.durations = durations;
	}

	/** Lance la boucle si elle ne tourne pas déjà, et règle son volume. Un départ manqué sera retenté. */
	void play(Sounds music, boolean ducked) {
		if (music != playing && output.loop(music, (float) (resume.shareFor(music) * seconds(music)))) {
			playing = music;
		}
		if (music == playing) {
			output.setVolume(music, ducked ? DUCKED_VOLUME : 1);
		}
	}

	/** Coupe la boucle si c'est elle qui tourne, en retenant où elle en est. */
	void stop(Sounds music) {
		if (music != playing) {
			return;
		}
		resume.remember(music, output.positionSeconds(music) % seconds(music) / seconds(music));
		output.stop(music);
		playing = null;
	}

	private double seconds(Sounds music) {
		return durations.of(music) / 1000.0;
	}
}
