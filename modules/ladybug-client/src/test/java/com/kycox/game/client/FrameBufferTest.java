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
package com.kycox.game.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.kycox.game.protocol.NoticeCode;
import com.kycox.game.protocol.ServerMessage;

/**
 * Le tampon de lecture : l'heure est donnée à la main, en millisecondes. Les images sont
 * reconnues à leur score.
 */
class FrameBufferTest {

	private final List<ServerMessage> released = new ArrayList<>();
	private final FrameBuffer buffer = new FrameBuffer(released::add);

	private static ServerMessage frame(int score) {
		return Messages.frame(score, List.of());
	}

	private List<Integer> scores() {
		return released.stream().filter(ServerMessage.Frame.class::isInstance)
		        .map(message -> ((ServerMessage.Frame) message).score()).toList();
	}

	@Test
	void aSingleFrameWaitsForTheBufferToFillThenIsReleasedAlone() {
		buffer.push(frame(1), 1000);
		buffer.tick(1000 + 2 * FrameBuffer.BEAT_MILLIS);
		assertThat(released).isEmpty();

		buffer.tick(1000 + FrameBuffer.START_DEPTH * FrameBuffer.BEAT_MILLIS);

		assertThat(scores()).containsExactly(1);
	}

	@Test
	void theThirdFrameStartsThePlayback() {
		buffer.push(frame(1), 1000);
		buffer.push(frame(2), 1010);
		assertThat(released).isEmpty();

		buffer.push(frame(3), 1020);

		assertThat(scores()).containsExactly(1);
		assertThat(buffer.pending()).isEqualTo(2);
	}

	@Test
	void framesAreReleasedOnePerBeatWhateverTheirArrival() {
		buffer.push(frame(1), 1000);
		buffer.push(frame(2), 1000);
		buffer.push(frame(3), 1000);
		assertThat(scores()).containsExactly(1);

		buffer.tick(1000 + FrameBuffer.BEAT_MILLIS - 5);
		assertThat(scores()).containsExactly(1);

		buffer.tick(1000 + FrameBuffer.BEAT_MILLIS);
		assertThat(scores()).containsExactly(1, 2);
	}

	@Test
	void aLateFrameFollowedByTwoPressedOnesStillComesOutOneByOne() {
		for (var score = 1; score <= 3; score++) {
			buffer.push(frame(score), 1000);
		}
		buffer.push(frame(4), 1120); // en retard, puis deux collées
		buffer.push(frame(5), 1121);
		buffer.push(frame(6), 1121);

		assertThat(scores()).containsExactly(1, 2);
		for (var now = 1160; now <= 1400; now += 4) {
			buffer.tick(now);
		}
		assertThat(scores()).containsExactly(1, 2, 3, 4, 5, 6);
	}

	@Test
	void aFullBufferSpeedsUpAndAnEmptyOneSlowsDown() {
		for (var score = 1; score <= 6; score++) {
			buffer.push(frame(score), 1000);
		}
		// la première sort avec 2 images derrière elle : battement normal (40 ms)
		buffer.tick(1039);
		assertThat(scores()).containsExactly(1);
		buffer.tick(1040);
		assertThat(scores()).containsExactly(1, 2);
		// il en reste 4 : le battement raccourcit (36 ms)
		buffer.tick(1075);
		assertThat(scores()).containsExactly(1, 2);
		buffer.tick(1076);
		assertThat(scores()).containsExactly(1, 2, 3);
	}

	@Test
	void anOverflowReleasesEverythingButTheStartDepth() {
		for (var score = 1; score <= FrameBuffer.MAX_DEPTH + 2; score++) {
			buffer.push(frame(score), 1000);
		}

		// le rattrapage laisse trois images, et l'heure de la suivante est « maintenant » : une sort aussitôt
		assertThat(scores()).hasSize(FrameBuffer.MAX_DEPTH + 2 - FrameBuffer.START_DEPTH + 1).startsWith(1);
		assertThat(buffer.pending()).isEqualTo(FrameBuffer.START_DEPTH - 1);
	}

	@Test
	void aLayoutLeavesWithoutTakingABeat() {
		buffer.push(Messages.layout(), 1000);

		assertThat(released).hasSize(1);
		assertThat(buffer.pending()).isZero();
	}

	@Test
	void aLayoutKeepsItsPlaceAmongTheFrames() {
		buffer.push(frame(1), 1000);
		buffer.push(frame(2), 1000);
		buffer.push(Messages.layout(), 1000);
		buffer.push(frame(3), 1000);

		assertThat(released).hasSize(1);
		buffer.tick(1000 + FrameBuffer.BEAT_MILLIS);
		buffer.tick(1000 + 2 * FrameBuffer.BEAT_MILLIS);

		assertThat(released.get(1)).isInstanceOf(ServerMessage.Frame.class);
		assertThat(released.get(2)).isInstanceOf(ServerMessage.Layout.class);
	}

	@Test
	void aFrameThatIsLateStartsAgainFromNowInsteadOfCatchingUpThePast() {
		for (var score = 1; score <= 3; score++) {
			buffer.push(frame(score), 1000);
		}
		buffer.tick(1000 + 2 * FrameBuffer.BEAT_MILLIS);
		assertThat(scores()).containsExactly(1, 2, 3);

		buffer.push(frame(4), 5000); // la fenêtre a dormi
		buffer.push(frame(5), 5000);
		buffer.push(frame(6), 5000);

		assertThat(scores()).containsExactly(1, 2, 3, 4);
		buffer.tick(5000 + 44); // le tampon s'était vidé : le battement s'allonge
		assertThat(scores()).containsExactly(1, 2, 3, 4, 5);
	}

	@Test
	void clearThrowsAwayWhatWaitsAndStartsTheFillingAgain() {
		buffer.push(frame(1), 1000);
		buffer.push(frame(2), 1000);

		buffer.clear();

		assertThat(buffer.pending()).isZero();
		buffer.push(frame(7), 2000);
		buffer.push(frame(8), 2000);
		assertThat(released).isEmpty();
		buffer.push(frame(9), 2000);
		assertThat(scores()).containsExactly(7);
	}

	@Test
	void onlyLayoutsAndFramesPassThroughTheBuffer() {
		var notice = new ServerMessage.Notice(NoticeCode.GHOST_RETURNED);

		assertThat(FrameBuffer.isPaced(notice)).isFalse();
		assertThat(FrameBuffer.isPaced(frame(1))).isTrue();
		assertThat(FrameBuffer.isPaced(Messages.layout())).isTrue();
		assertThatThrownBy(() -> buffer.push(notice, 0)).isInstanceOf(IllegalArgumentException.class);
	}
}
