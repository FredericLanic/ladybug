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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

class GameAudioTest {
	private static final long SOUND_MILLISECONDS = 500;
	private static final List<Sounds> EFFECT = List.of(Sounds.LADYBUG_CHOMP);

	private final SoundOutput output = mock(SoundOutput.class);
	private final GameAudio audio = new GameAudio(sound -> SOUND_MILLISECONDS);

	@BeforeEach
	void connect() {
		when(output.play(Sounds.LADYBUG_CHOMP)).thenReturn(true);
		audio.connect(output, MutePreference.forgetful());
	}

	private static long millis(long value) {
		return TimeUnit.MILLISECONDS.toNanos(value);
	}

	@Test
	@DisplayName("un son en cours n'est pas relancé ; fini, il repart")
	void aPlayingSoundIsNotStartedAgain() {
		audio.play(EFFECT, 0);
		audio.play(EFFECT, millis(SOUND_MILLISECONDS - 1));
		verify(output, times(1)).play(Sounds.LADYBUG_CHOMP);

		audio.play(EFFECT, millis(SOUND_MILLISECONDS));
		verify(output, times(2)).play(Sounds.LADYBUG_CHOMP);
	}

	@Test
	@DisplayName("un son qui n'a pas pu partir est retenté au battement suivant")
	void aMissedStartIsRetried() {
		when(output.play(Sounds.LADYBUG_CHOMP)).thenReturn(false, true);

		audio.play(EFFECT, 0);
		audio.play(EFFECT, millis(1));

		verify(output, times(2)).play(Sounds.LADYBUG_CHOMP);
	}

	@Test
	@DisplayName("un son coupé peut repartir tout de suite")
	void aStoppedSoundCanStartAgain() {
		audio.play(EFFECT, 0);
		audio.play(List.of(Sounds.LADYBUG_IS_DYING), millis(1));
		audio.play(EFFECT, millis(2));

		verify(output).stop(Sounds.LADYBUG_CHOMP);
		verify(output, times(2)).play(Sounds.LADYBUG_CHOMP);
	}

	@Test
	@DisplayName("la musique du niveau tourne en boucle, puis se coupe une seule fois quand on ne la demande plus")
	void theLevelMusicLoopsThenStopsOnce() {
		when(output.loop(Sounds.PURE_RACEWAY_1, 0)).thenReturn(true);

		audio.play(List.of(Sounds.PURE_RACEWAY_1), 0);
		audio.play(List.of(), millis(1));
		audio.play(List.of(), millis(2));

		verify(output).loop(Sounds.PURE_RACEWAY_1, 0);
		verify(output).stop(Sounds.PURE_RACEWAY_1);
		verify(output, never()).play(Sounds.PURE_RACEWAY_1);
	}

	@Test
	@DisplayName("muet, tout s'arrête et plus rien ne part ; remis, les sons reviennent")
	void mutedNothingIsPlayed() {
		audio.play(EFFECT, 0);
		audio.toggleMuted();
		audio.play(EFFECT, millis(1));
		verify(output).stop(Sounds.LADYBUG_CHOMP);
		verify(output, times(1)).play(Sounds.LADYBUG_CHOMP);

		audio.toggleMuted();
		audio.play(EFFECT, millis(2));
		verify(output, times(2)).play(Sounds.LADYBUG_CHOMP);
	}

	@Test
	@DisplayName("la pause et la reprise passent à la sortie audio")
	void pauseAndResumeReachTheOutput() {
		audio.pause();
		verify(output).pause();
		verify(output, never()).resume();

		audio.resume();
		verify(output).resume();
	}
}
