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
package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.tools.Position;

/** Ce qui change d'une image à l'autre (étape W10). */
class FrameDifferTest {
	private static final CellContent GUM = new CellContent(new Position(1, 1), true, false, 0);

	static Frame frame(int score, List<CellContent> contents, List<Sounds> sounds) {
		return new Frame(2, GameStatus.IN_GAME, 1, score, 1, List.of(), List.of(), List.of(), List.of(), false,
		        List.of(), contents, List.of(), List.of(), List.of(), List.of(), sounds);
	}

	@Test
	void twoIdenticalFramesGiveAnEmptyDelta() {
		var delta = FrameDiffer.diff(frame(100, List.of(GUM), List.of()), frame(100, List.of(GUM), List.of()));

		assertThat(delta.layoutVersion()).isEqualTo(2);
		assertThat(delta).usingRecursiveComparison().ignoringFields("layoutVersion").isEqualTo(
		        new com.kycox.game.protocol.ServerMessage.FrameDelta(2, null, null, null, null, null, null, null, null,
		                null, null, null, null, null, null, null, null, null));
	}

	@Test
	void onlyTheFieldsThatChangedAreKept() {
		var delta = FrameDiffer.diff(frame(100, List.of(GUM), List.of()), frame(200, List.of(), List.of()));

		assertThat(delta.score()).isEqualTo(200);
		assertThat(delta.contents()).isEmpty();
		assertThat(delta.status()).isNull();
		assertThat(delta.ghosts()).isNull();
	}

	@Test
	void soundsAreSentAgainEvenIfTheyDidNotChange() {
		var sounds = List.of(Sounds.GHOST_EATEN);

		var delta = FrameDiffer.diff(frame(100, List.of(), sounds), frame(100, List.of(), sounds));

		assertThat(delta.sounds()).isEqualTo(sounds);
	}

	@Test
	void noSoundMeansAbsentField() {
		var delta = FrameDiffer.diff(frame(100, List.of(), List.of(Sounds.GHOST_EATEN)), frame(100, List.of(), List.of()));

		assertThat(delta.sounds()).isNull();
		assertThat(delta.scoreMessages()).isNull();
	}
}
