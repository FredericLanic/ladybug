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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.concurrent.atomic.AtomicInteger;

import javax.sound.sampled.Clip;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

/**
 * Les clips côté vue, avec un faux chargeur : on vérifie le cache, l'échec sans carte son et
 * l'arrêt, sans jamais toucher à une vraie sortie audio.
 */
class SoundClipsTest {

	@Test
	@DisplayName("un son est chargé à la première demande, puis gardé")
	void clipIsLoadedOnceThenKept() {
		var loads = new AtomicInteger();
		var clip = mock(Clip.class);
		var clips = new SoundClips(sound -> {
			loads.incrementAndGet();
			return clip;
		});

		assertThat(clips.clipOf(Sounds.LADYBUG_CHOMP)).isSameAs(clip);
		assertThat(clips.clipOf(Sounds.LADYBUG_CHOMP)).isSameAs(clip);
		assertThat(loads).hasValue(1);
	}

	@Test
	@DisplayName("sans carte son, le son est absent et le chargement n'est pas retenté à chaque battement")
	void failedLoadGivesNullAndIsNotRetried() {
		var loads = new AtomicInteger();
		var clips = new SoundClips(sound -> {
			loads.incrementAndGet();
			throw new IllegalArgumentException("no line matching interface Clip is supported");
		});

		assertThat(clips.clipOf(Sounds.GHOST_EATEN)).isNull();
		assertThat(clips.clipOf(Sounds.GHOST_EATEN)).isNull();
		assertThat(loads).hasValue(1);
	}

	@Test
	@DisplayName("le préchargement compte les sons disponibles")
	void preloadCountsAvailableSounds() {
		var clips = new SoundClips(sound -> {
			if (sound == Sounds.JOYFUL_JUNGLE_1) {
				throw new IllegalStateException("indisponible");
			}
			return mock(Clip.class);
		});

		assertThat(clips.preloadAll()).isEqualTo(Sounds.values().length - 1);
	}

	@Test
	@DisplayName("arrêter un son l'arrête et le remet au début ; un son jamais chargé est ignoré")
	void stopRewindsTheClip() {
		var clip = mock(Clip.class);
		var clips = new SoundClips(sound -> clip);
		clips.clipOf(Sounds.JOYFUL_JUNGLE_2);

		clips.stop(Sounds.JOYFUL_JUNGLE_2);
		clips.stop(Sounds.JOYFUL_JUNGLE_3);

		verify(clip).stop();
		verify(clip).setFramePosition(0);
	}

	@Test
	@DisplayName("le vrai chargeur lit le fichier WAV, ou laisse le jeu muet sans carte son")
	void theRealLoaderReadsTheWavFileOrStaysSilent() {
		var clips = new SoundClips();

		var clip = clips.clipOf(Sounds.LADYBUG_EXTRA_PAC);
		clips.stop(Sounds.LADYBUG_EXTRA_PAC);

		try {
			assertThat(clip == null || clip.isOpen()).isTrue();
		} finally {
			if (clip != null) {
				clip.close();
			}
		}
	}
}
