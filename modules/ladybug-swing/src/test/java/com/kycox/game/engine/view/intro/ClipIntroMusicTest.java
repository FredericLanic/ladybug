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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.preferences.LocalPreferences;

class ClipIntroMusicTest {
	private final LocalPreferences preferences = new LocalPreferences();
	private final Clip clip = mock(Clip.class);
	private final ClipIntroMusic music = new ClipIntroMusic(preferences, () -> clip);

	@Test
	@DisplayName("La musique démarre, puis s'arrête une seule fois")
	void itPlaysThenStops() {
		music.play();
		music.stop();
		music.stop();

		verify(clip).start();
		verify(clip, times(1)).close();
	}

	@Test
	@DisplayName("Le fichier de l'intro se lit et s'ouvre dans le lecteur")
	void theFileIsOpenedInTheClip() throws Exception {
		assertThat(ClipIntroMusic.openClip(() -> clip)).isSameAs(clip);

		verify(clip).open(any(AudioInputStream.class));
	}

	@Test
	@DisplayName("Un lecteur qui refuse le fichier est refermé")
	void aRefusedFileClosesTheClip() throws Exception {
		doThrow(new LineUnavailableException()).when(clip).open(any(AudioInputStream.class));

		assertThatThrownBy(() -> ClipIntroMusic.openClip(() -> clip)).isInstanceOf(LineUnavailableException.class);

		verify(clip).close();
	}

	@Test
	@DisplayName("Le jeu construit la musique sans ouvrir de son")
	void nothingIsOpenedBeforePlaying() {
		assertThatCode(() -> new ClipIntroMusic(preferences).stop()).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("Son coupé : rien ne joue")
	void aMutedGameStaysSilent() {
		preferences.toggleSound();

		music.play();
		music.stop();

		verifyNoInteractions(clip);
	}

	@Test
	@DisplayName("Sans sortie audio, l'intro continue en silence")
	void aMissingOutputIsNotFatal() {
		var broken = new ClipIntroMusic(preferences, () -> {
			throw new IllegalStateException("pas de sortie audio");
		});

		assertThatCode(() -> {
			broken.play();
			broken.stop();
		}).doesNotThrowAnyException();
	}
}
