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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.kycox.game.constant.sounds.Sounds;

class GdxSoundOutputTest {
	/** Menu, début et fin de niveau, et les quatre vitesses des trois musiques d'ambiance. */
	private static final int TUNES = 3 + 4 * 3;

	private final Audio audio = mock(Audio.class);
	private final Files files = mock(Files.class);
	private final Sound effect = mock(Sound.class);
	private final Music music = mock(Music.class);

	@BeforeEach
	void everySoundLoads() {
		when(files.internal(anyString())).thenReturn(mock(FileHandle.class));
		when(audio.newSound(any())).thenReturn(effect);
		when(audio.newMusic(any())).thenReturn(music);
	}

	@Test
	@DisplayName("les musiques sont lues au fil de l'eau, le reste gardé en mémoire")
	void tunesAreStreamedAndEffectsKept() {
		new GdxSoundOutput(audio, files);

		verify(audio, times(TUNES)).newMusic(any());
		verify(audio, times(Sounds.values().length - TUNES)).newSound(any());
		verify(files).internal("sound/wav/ladybug_chomp.wav");
	}

	@Test
	@DisplayName("jouer et couper un effet ou une musique")
	void playsAndStops() {
		var output = new GdxSoundOutput(audio, files);

		assertThat(output.play(Sounds.LADYBUG_CHOMP)).isTrue();
		assertThat(output.play(Sounds.MENU_MUSIC)).isTrue();
		output.stop(Sounds.LADYBUG_CHOMP);
		output.stop(Sounds.MENU_MUSIC);

		verify(effect).stop();
		verify(music).stop();
	}

	@Test
	@DisplayName("une musique tourne en boucle depuis l'endroit demandé, à son volume")
	void aMusicLoopsFromThePlaceAsked() {
		var output = new GdxSoundOutput(audio, files);
		when(music.getPosition()).thenReturn(4f);

		assertThat(output.loop(Sounds.JOYFUL_JUNGLE_1, 2f)).isTrue();
		output.setVolume(Sounds.JOYFUL_JUNGLE_1, 0.5f);

		verify(music).setLooping(true);
		verify(music).setPosition(2f);
		verify(music).setVolume(0.5f);
		assertThat(output.positionSeconds(Sounds.JOYFUL_JUNGLE_1)).isEqualTo(4f);
	}

	@Test
	@DisplayName("une musique illisible ne boucle pas")
	void anUnreadableMusicDoesNotLoop() {
		when(audio.newMusic(any())).thenThrow(new GdxRuntimeException("unreadable"));
		var output = new GdxSoundOutput(audio, files);

		assertThat(output.loop(Sounds.JOYFUL_JUNGLE_1, 0)).isFalse();
		output.setVolume(Sounds.JOYFUL_JUNGLE_1, 1);
		assertThat(output.positionSeconds(Sounds.JOYFUL_JUNGLE_1)).isZero();
	}

	@Test
	@DisplayName("un effet pas encore chargé est signalé comme non joué")
	void aSoundNotReadyIsReported() {
		when(effect.play()).thenReturn(-1L);

		assertThat(new GdxSoundOutput(audio, files).play(Sounds.LADYBUG_CHOMP)).isFalse();
	}

	@Test
	@DisplayName("des sons illisibles laissent le jeu muet sans planter")
	void unreadableSoundsAreSilent() {
		when(audio.newSound(any())).thenThrow(new GdxRuntimeException("unreadable"));
		when(audio.newMusic(any())).thenThrow(new GdxRuntimeException("unreadable"));
		var output = new GdxSoundOutput(audio, files);

		Stream.of(Sounds.values()).forEach(sound -> assertThat(output.play(sound)).isFalse());
		assertThatCode(() -> {
			output.stop(Sounds.LADYBUG_CHOMP);
			output.pause();
			output.resume();
			output.dispose();
		}).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("la reprise relance les musiques qui jouaient, pas les autres")
	void resumeRestartsOnlyThePlayingTunes() {
		var output = new GdxSoundOutput(audio, files);
		output.pause();
		output.resume();
		verify(music, never()).play();

		when(music.isPlaying()).thenReturn(true);
		output.pause();
		output.resume();

		verify(music, times(TUNES)).play();
		verify(effect, times(2 * (Sounds.values().length - TUNES))).resume();
	}

	@Test
	@DisplayName("une musique coupée pendant la pause ne repart pas")
	void aStoppedTuneStaysStopped() {
		var output = new GdxSoundOutput(audio, files);
		when(music.isPlaying()).thenReturn(true);
		output.pause();
		Stream.of(Sounds.values()).forEach(output::stop);

		output.resume();

		verify(music, never()).play();
	}

	@Test
	@DisplayName("tous les sons sont libérés à la fermeture")
	void everythingIsReleased() {
		new GdxSoundOutput(audio, files).dispose();

		verify(music, times(TUNES)).dispose();
		verify(effect, times(Sounds.values().length - TUNES)).dispose();
	}
}
