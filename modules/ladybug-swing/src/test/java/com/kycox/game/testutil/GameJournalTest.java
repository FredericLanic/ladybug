/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.testutil;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.tools.GameMainConstants;

/**
 * Le journal note ce qui change dans la partie (étape 3.5.2b).
 */
@Tag("integration")
class GameJournalTest {
	@TempDir
	Path saveDirectory;

	@Test
	void journalFollowsTheGame() {
		try (var game = GameDriver.start(42, saveDirectory)) {
			GameDriverTest.startLevelOne(game);
			game.inputs().ladybug().request(GameMainConstants.POINT_LEFT);
			game.beats(100);

			var lines = game.journal().lines();
			assertThat(lines.get(0)).isEqualTo("SEED 42");
			assertThat(lines).anyMatch(line -> line.endsWith("STATUS PROGRAM_PRESENTATION"))
			        .anyMatch(line -> line.endsWith("STATUS IN_GAME"))
			        .anyMatch(line -> line.contains(" LEVEL 1"))
			        .anyMatch(line -> line.contains(" SCORE "))
			        .anyMatch(line -> line.contains(" STATE ladybug=("));
			// une ligne STATE par seconde de jeu
			var beats = game.beatCount();
			assertThat(lines.stream().filter(line -> line.contains(" STATE ")).count())
			        .isEqualTo(beats / GameJournal.STATE_PERIOD);
		}
	}
}
