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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.presentation.intro.IntroMusic;

class IntroPlayerTest {
	private final IntroPainter painter = mock(IntroPainter.class);
	private final Runnable next = mock(Runnable.class);
	private final IntroMusic music = mock(IntroMusic.class);
	private final IntroPlayer intro = new IntroPlayer(painter, music, next);

	@Test
	@DisplayName("La suite attend la fin de l'intro, puis elle est lancée une seule fois")
	void theGameFollowsTheEnd() {
		for (var frame = 0; frame < 60; frame++) {
			intro.play(0.1f, 720, 1600);
		}
		verify(next, never()).run();

		for (var frame = 0; frame < 20; frame++) {
			intro.play(0.1f, 720, 1600);
		}

		assertThat(intro.isPlaying()).isFalse();
		verify(next, times(1)).run();
		verify(painter, times(1)).dispose();
		verify(music, times(1)).play();
		verify(music).stop();
	}

	@Test
	@DisplayName("Une image très en retard n'avance que d'un petit pas")
	void aLateFrameDoesNotSkipTheIntro() {
		intro.play(60, 720, 1600);
		intro.play(60, 720, 1600);

		assertThat(intro.isPlaying()).isTrue();
		verify(painter, times(2)).paint(any(), anyInt(), anyInt());
	}

	@Test
	@DisplayName("Un toucher la passe quand le doigt se lève, pas le geste qui a ouvert le jeu")
	void aTouchSkipsItOnRelease() {
		intro.touchUp(0, 0, 0, 0);
		assertThat(intro.isPlaying()).isTrue();

		intro.touchDown(0, 0, 0, 0);
		assertThat(intro.isPlaying()).isTrue();
		intro.touchUp(0, 0, 0, 0);

		assertThat(intro.isPlaying()).isFalse();
		verify(next).run();
	}

	@Test
	@DisplayName("Une touche la passe aussi")
	void aKeySkipsIt() {
		intro.keyDown(1);
		intro.keyUp(1);

		assertThat(intro.isPlaying()).isFalse();
	}
}
