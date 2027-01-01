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
package com.kycox.game.libgdx;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.kycox.game.libgdx.scene.MutePreference;
import com.kycox.game.presentation.intro.IntroMusic;

/** La musique de l'intro sur Android et dans la version libGDX. */
final class GdxIntroMusic implements IntroMusic {
	private static final Logger logger = LoggerFactory.getLogger(GdxIntroMusic.class);

	private final Audio audio;
	private final Files files;
	private final MutePreference mute;
	private Music music;

	GdxIntroMusic(Audio audio, Files files, MutePreference mute) {
		this.audio = audio;
		this.files = files;
		this.mute = mute;
	}

	@Override
	public void play() {
		if (mute.isMuted()) {
			return;
		}
		try {
			music = audio.newMusic(files.internal(FILE));
			music.play();
		} catch (GdxRuntimeException e) {
			logger.warn("Musique de l'intro indisponible : {}", e.toString());
		}
	}

	@Override
	public void stop() {
		if (music != null) {
			music.dispose();
			music = null;
		}
	}
}
