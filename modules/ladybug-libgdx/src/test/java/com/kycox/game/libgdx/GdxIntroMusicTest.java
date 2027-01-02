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

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.kycox.game.libgdx.scene.MutePreference;

class GdxIntroMusicTest {
	private final Audio audio = mock(Audio.class);
	private final Music track = mock(Music.class);
	private final MutePreference mute = mock(MutePreference.class);
	private final GdxIntroMusic music = new GdxIntroMusic(audio, mock(Files.class), mute);

	@Test
	@DisplayName("La musique démarre, puis est libérée une seule fois")
	void itPlaysThenStops() {
		when(audio.newMusic(any())).thenReturn(track);

		music.play();
		music.stop();
		music.stop();

		verify(track).play();
		verify(track, times(1)).dispose();
	}

	@Test
	@DisplayName("Son coupé : rien ne joue")
	void aMutedGameStaysSilent() {
		when(mute.isMuted()).thenReturn(true);

		music.play();

		verifyNoInteractions(audio);
	}

	@Test
	@DisplayName("Un fichier illisible laisse l'intro muette")
	void anUnreadableFileIsNotFatal() {
		when(audio.newMusic(any())).thenThrow(new GdxRuntimeException("illisible"));

		assertThatCode(() -> {
			music.play();
			music.stop();
		}).doesNotThrowAnyException();
	}
}
