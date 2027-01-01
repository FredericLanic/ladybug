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
package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.tools.GameRandom;

class LevelMusicDrawTest {

	private static List<LevelMusic> drawnWithSeed(long seed) {
		GameRandom.reseed(seed);
		var level = new LevelState();
		return IntStream.range(0, 60).mapToObj(i -> {
			level.drawLevelMusic();
			return level.getLevelMusic();
		}).toList();
	}

	@Test
	@DisplayName("deux niveaux de suite n'ont jamais la même musique, et toutes sortent")
	void neverTheSameMusicTwiceInARow() {
		var drawn = drawnWithSeed(42);

		assertThat(IntStream.range(1, drawn.size())).allMatch(i -> drawn.get(i) != drawn.get(i - 1));
		assertThat(drawn).contains(LevelMusic.values());
	}

	@Test
	@DisplayName("la même graine redonne les mêmes musiques")
	void theSameSeedGivesTheSameMusics() {
		assertThat(drawnWithSeed(7)).isEqualTo(drawnWithSeed(7));
	}

	@Test
	@DisplayName("le tirage de la musique ne décale pas les autres tirages de la partie")
	void drawingTheMusicDoesNotShiftTheGameRandom() {
		GameRandom.reseed(3);
		var expected = GameRandom.nextInt(1000);
		GameRandom.reseed(3);
		new LevelState().drawLevelMusic();

		assertThat(GameRandom.nextInt(1000)).isEqualTo(expected);
	}
}
