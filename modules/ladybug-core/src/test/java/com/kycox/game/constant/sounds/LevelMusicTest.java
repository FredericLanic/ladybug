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
package com.kycox.game.constant.sounds;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LevelMusicTest {

	@Test
	@DisplayName("une vitesse sait à quel morceau elle appartient ; un effet n'en a aucun")
	void aTierKnowsItsTrack() {
		assertThat(LevelMusic.of(Sounds.PURE_RACEWAY_3)).contains(LevelMusic.PURE_RACEWAY);
		assertThat(LevelMusic.of(Sounds.LADYBUG_CHOMP)).isEmpty();
	}

	@Test
	@DisplayName("les musiques de niveau sont les vitesses de tous les morceaux, et elles seules")
	void everyTierOfEveryTrackIsALevelMusic() {
		assertThat(LevelMusic.allTiers()).containsExactlyInAnyOrderElementsOf(
		        Arrays.stream(LevelMusic.values()).flatMap(music -> music.tiers().stream()).toList());
		assertThat(LevelMusic.isLevelMusic(Sounds.SKY_BLUE_STREET_4)).isTrue();
		assertThat(LevelMusic.isLevelMusic(Sounds.GAME_BEGIN_LEVEL)).isFalse();
	}
}
