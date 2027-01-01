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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

class LevelMusicPlayerTest {
	private final SoundClips soundClips = mock(SoundClips.class);
	private final LevelMusicPlayer player = new LevelMusicPlayer(soundClips);

	private Clip clipFor(Sounds sound, int frames) {
		var clip = mock(Clip.class);
		when(clip.getFrameLength()).thenReturn(frames);
		when(soundClips.clipOf(sound)).thenReturn(clip);
		return clip;
	}

	@Test
	@DisplayName("redemandée à chaque battement, la boucle n'est lancée qu'une fois, depuis le début")
	void theLoopIsStartedOnce() {
		var clip = clipFor(Sounds.JOYFUL_JUNGLE_1, 1_000);

		player.play(Sounds.JOYFUL_JUNGLE_1, false);
		player.play(Sounds.JOYFUL_JUNGLE_1, false);

		verify(clip, times(1)).loop(Clip.LOOP_CONTINUOUSLY);
		verify(clip).setFramePosition(0);
	}

	@Test
	@DisplayName("à la vitesse suivante, la mélodie reprend au même endroit")
	void theNextTierGoesOnAtTheSamePlace() {
		var calm = clipFor(Sounds.JOYFUL_JUNGLE_1, 1_000);
		var fast = clipFor(Sounds.JOYFUL_JUNGLE_2, 800);
		player.play(Sounds.JOYFUL_JUNGLE_1, false);
		when(calm.getFramePosition()).thenReturn(1_250); // déjà un tour et un quart

		player.stop(Sounds.JOYFUL_JUNGLE_1);
		player.play(Sounds.JOYFUL_JUNGLE_2, false);

		verify(soundClips).stop(Sounds.JOYFUL_JUNGLE_1);
		verify(fast).setFramePosition(200);
	}

	@Test
	@DisplayName("un autre morceau commence au début")
	void anotherTrackStartsFromTheBeginning() {
		var first = clipFor(Sounds.JOYFUL_JUNGLE_1, 1_000);
		var other = clipFor(Sounds.PURE_RACEWAY_1, 1_000);
		player.play(Sounds.JOYFUL_JUNGLE_1, false);
		when(first.getFramePosition()).thenReturn(500);

		player.stop(Sounds.JOYFUL_JUNGLE_1);
		player.play(Sounds.PURE_RACEWAY_1, false);

		verify(other).setFramePosition(0);
	}

	@Test
	@DisplayName("arrêter une musique qui ne tourne pas ne fait rien")
	void stoppingAnIdleMusicDoesNothing() {
		player.stop(Sounds.SKY_BLUE_STREET_1);

		verify(soundClips, never()).stop(Sounds.SKY_BLUE_STREET_1);
	}

	@Test
	@DisplayName("le volume baisse quand la musique doit se faire discrète, puis remonte")
	void theVolumeIsDucked() {
		var clip = clipFor(Sounds.JOYFUL_JUNGLE_1, 1_000);
		var gain = mock(FloatControl.class);
		when(clip.isControlSupported(FloatControl.Type.MASTER_GAIN)).thenReturn(true);
		when(clip.getControl(FloatControl.Type.MASTER_GAIN)).thenReturn(gain);

		player.play(Sounds.JOYFUL_JUNGLE_1, true);
		player.play(Sounds.JOYFUL_JUNGLE_1, false);

		verify(gain).setValue(-6f);
		verify(gain).setValue(0f);
	}

	@Test
	@DisplayName("sans sortie audio, le jeu reste muet sans planter")
	void aMissingClipIsIgnored() {
		player.play(Sounds.JOYFUL_JUNGLE_1, false);
		player.stop(Sounds.JOYFUL_JUNGLE_1);

		verify(soundClips, never()).stop(Sounds.JOYFUL_JUNGLE_1);
	}
}
