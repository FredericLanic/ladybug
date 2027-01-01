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
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoopStreamTest {
	private static final int RATE = LoopStream.SAMPLES_PER_SECOND;

	private final LoopStream stream = new LoopStream();

	@Test
	@DisplayName("la boucle reprend à son début sans trou, même plusieurs fois dans un morceau")
	void theLoopWrapsAroundWithoutAGap() {
		var chunk = new short[5];
		stream.start(new short[] { 1, 2, 3 }, 0);

		assertThat(stream.fill(chunk)).isTrue();
		assertThat(chunk).containsExactly((short) 1, (short) 2, (short) 3, (short) 1, (short) 2);

		stream.fill(chunk);
		assertThat(chunk).containsExactly((short) 3, (short) 1, (short) 2, (short) 3, (short) 1);
	}

	@Test
	@DisplayName("une autre boucle part de l'endroit demandé, et la position suit")
	void anotherLoopStartsAtThePlaceAsked() {
		var samples = new short[2 * RATE];
		samples[RATE] = 7;
		var chunk = new short[RATE / 2];

		stream.start(samples, 1);
		assertThat(stream.positionSeconds()).isEqualTo(1);
		stream.fill(chunk);

		assertThat(chunk[0]).isEqualTo((short) 7);
		assertThat(stream.positionSeconds()).isEqualTo(1.5f);
	}

	@Test
	void aPlaceBeyondTheEndGoesOnInTheNextRound() {
		stream.start(new short[RATE], 2.5f);

		assertThat(stream.positionSeconds()).isEqualTo(0.5f);
	}

	@Test
	@DisplayName("arrêté, le flux ne donne plus rien et revient à zéro")
	void aStoppedStreamIsSilent() {
		var chunk = new short[] { 9 };
		stream.start(new short[] { 1, 2 }, 0);
		stream.fill(chunk);

		stream.stop();

		assertThat(stream.fill(chunk)).isFalse();
		assertThat(chunk).containsExactly((short) 1);
		assertThat(stream.positionSeconds()).isZero();
	}

	@Test
	void anEmptyLoopIsRefused() {
		assertThatIllegalArgumentException().isThrownBy(() -> stream.start(new short[0], 0));
	}
}
