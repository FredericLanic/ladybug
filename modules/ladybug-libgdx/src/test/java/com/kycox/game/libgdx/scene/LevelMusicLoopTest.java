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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

class LevelMusicLoopTest {
	private final SoundOutput output = mock(SoundOutput.class);
	/** Des boucles de dix secondes, sauf la deuxième vitesse, plus courte. */
	private final LevelMusicLoop loop = new LevelMusicLoop(output,
	        sound -> sound == Sounds.JOYFUL_JUNGLE_2 ? 8_000 : 10_000);

	@BeforeEach
	void everyLoopStarts() {
		when(output.loop(any(), anyFloat())).thenReturn(true);
	}

	@Test
	@DisplayName("redemandée à chaque battement, la boucle n'est lancée qu'une fois")
	void theLoopIsStartedOnce() {
		loop.play(Sounds.JOYFUL_JUNGLE_1);
		loop.play(Sounds.JOYFUL_JUNGLE_1);

		verify(output, times(1)).loop(Sounds.JOYFUL_JUNGLE_1, 0);
	}

	@Test
	@DisplayName("à la vitesse suivante, la mélodie reprend au même endroit ; un autre morceau au début")
	void theNextTierGoesOnAtTheSamePlace() {
		loop.play(Sounds.JOYFUL_JUNGLE_1);
		when(output.positionSeconds(Sounds.JOYFUL_JUNGLE_1)).thenReturn(12.5f); // un tour et un quart
		loop.stop(Sounds.JOYFUL_JUNGLE_1);
		loop.play(Sounds.JOYFUL_JUNGLE_2);

		verify(output).stop(Sounds.JOYFUL_JUNGLE_1);
		verify(output).loop(Sounds.JOYFUL_JUNGLE_2, 2);

		loop.stop(Sounds.JOYFUL_JUNGLE_2);
		loop.play(Sounds.PURE_RACEWAY_1);
		verify(output).loop(Sounds.PURE_RACEWAY_1, 0);
	}

	@Test
	@DisplayName("un départ manqué est retenté")
	void aMissedStartIsRetried() {
		when(output.loop(any(), anyFloat())).thenReturn(false, true);

		loop.play(Sounds.JOYFUL_JUNGLE_1);
		loop.play(Sounds.JOYFUL_JUNGLE_1);

		verify(output, times(2)).loop(Sounds.JOYFUL_JUNGLE_1, 0);
	}

	@Test
	@DisplayName("sans sortie audio, la boucle reste muette sans planter")
	void theSilentOutputStaysSilent() {
		var silent = SoundOutput.silent();
		var muted = new LevelMusicLoop(silent, sound -> 1_000);

		muted.play(Sounds.JOYFUL_JUNGLE_1);
		muted.stop(Sounds.JOYFUL_JUNGLE_1);
		assertThat(silent.play(Sounds.LADYBUG_CHOMP)).isFalse();
		silent.stop(Sounds.LADYBUG_CHOMP);
		silent.pause();
		silent.resume();

		assertThat(silent.positionSeconds(Sounds.JOYFUL_JUNGLE_1)).isZero();
	}
}
