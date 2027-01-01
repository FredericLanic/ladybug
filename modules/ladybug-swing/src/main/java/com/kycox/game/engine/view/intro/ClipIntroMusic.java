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
package com.kycox.game.engine.view.intro;

import java.util.concurrent.Callable;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.presentation.intro.IntroMusic;

/** La musique de l'intro au bureau. */
@GuiComponent
public class ClipIntroMusic implements IntroMusic {
	private static final Logger logger = LoggerFactory.getLogger(ClipIntroMusic.class);

	private final LocalPreferences localPreferences;
	private final Callable<Clip> opener;
	private Clip clip;

	@Autowired
	public ClipIntroMusic(LocalPreferences localPreferences) {
		this(localPreferences, () -> openClip(AudioSystem::getClip));
	}

	ClipIntroMusic(LocalPreferences localPreferences, Callable<Clip> opener) {
		this.localPreferences = localPreferences;
		this.opener = opener;
	}

	@Override
	public void play() {
		if (!localPreferences.isSoundActive()) {
			return;
		}
		try {
			clip = opener.call();
			clip.start();
		} catch (Exception e) {
			logger.warn("Musique de l'intro indisponible : {}", e.toString());
		}
	}

	@Override
	public void stop() {
		if (clip != null) {
			clip.close();
			clip = null;
		}
	}

	static Clip openClip(Callable<Clip> newClip) throws Exception {
		var url = ClipIntroMusic.class.getClassLoader().getResource(FILE);
		try (var stream = AudioSystem.getAudioInputStream(url)) {
			var clip = newClip.call();
			try {
				clip.open(stream);
			} catch (Exception e) {
				clip.close();
				throw e;
			}
			return clip;
		}
	}
}
