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
package com.kycox.game.engine.view.sound;

import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.presentation.MusicResume;

/**
 * La musique du niveau, en boucle. Les quatre vitesses d'un morceau ont les mêmes mesures : en passant
 * de l'une à l'autre, ou après une pause, la mélodie reprend là où elle s'était arrêtée.
 */
class LevelMusicPlayer {
	/** La baisse de volume quand la musique doit se faire discrète. */
	private static final float DUCKED_DECIBELS = -6f;

	private final SoundClips soundClips;
	/** La vitesse en cours ; {@code null} quand la musique se tait. */
	private Sounds playing;
	private final MusicResume resume = new MusicResume();

	LevelMusicPlayer(SoundClips soundClips) {
		this.soundClips = soundClips;
	}

	/** Lance la boucle si elle ne tourne pas déjà, et règle son volume. */
	void play(Sounds music, boolean ducked) {
		var clip = soundClips.clipOf(music);
		if (clip == null) {
			return; // pas de sortie audio : on reste muet
		}
		setVolume(clip, ducked);
		if (music != playing) {
			clip.setFramePosition((int) (resume.shareFor(music) * clip.getFrameLength()));
			clip.loop(Clip.LOOP_CONTINUOUSLY);
			playing = music;
		}
	}

	/** Coupe la boucle si c'est elle qui tourne, en retenant où elle en est. */
	void stop(Sounds music) {
		if (music != playing) {
			return;
		}
		var clip = soundClips.clipOf(music);
		resume.remember(music, (double) (clip.getFramePosition() % clip.getFrameLength()) / clip.getFrameLength());
		soundClips.stop(music);
		playing = null;
	}

	private static void setVolume(Clip clip, boolean ducked) {
		if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
			var gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
			gain.setValue(ducked ? DUCKED_DECIBELS : 0f);
		}
	}
}
