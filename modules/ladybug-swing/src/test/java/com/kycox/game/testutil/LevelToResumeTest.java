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
package com.kycox.game.testutil;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameStatus;

class LevelToResumeTest {
	private final LevelToResume levelToResume = new LevelToResume(9);

	@Test
	void isTheStartLevelBeforeAnyPlay() {
		assertThat(levelToResume.level()).isEqualTo(9);
	}

	@Test
	void followsTheLevelBeingPlayed() {
		levelToResume.observe(GameStatus.IN_GAME, 13);

		assertThat(levelToResume.level()).isEqualTo(13);
	}

	@Test
	void ignoresTheLevelShownByThePresentation() {
		levelToResume.observe(GameStatus.IN_GAME, 13);

		levelToResume.observe(GameStatus.PROGRAM_PRESENTATION, 1);

		assertThat(levelToResume.level()).isEqualTo(13);
	}
}
