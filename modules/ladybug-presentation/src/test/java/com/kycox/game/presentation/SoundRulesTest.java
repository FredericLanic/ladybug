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
package com.kycox.game.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

class SoundRulesTest {

	@Test
	@DisplayName("un son ordinaire ne coupe aucun autre effet")
	void anOrdinarySoundStopsNoOtherEffect() {
		var orders = SoundRules.ordersFor(List.of(Sounds.LADYBUG_CHOMP));

		assertThat(orders.stopped()).doesNotContain(Sounds.GHOST_EATEN, Sounds.GAME_BEGIN_LEVEL);
		assertThat(orders.played()).containsExactly(Sounds.LADYBUG_CHOMP);
	}

	@Test
	@DisplayName("sans demande, toutes les musiques de niveau se taisent")
	void levelMusicsStopWhenNoLongerRequested() {
		var stopped = SoundRules.ordersFor(List.of()).stopped();

		assertThat(stopped).hasSize(12).contains(Sounds.JOYFUL_JUNGLE_1, Sounds.PURE_RACEWAY_4);
	}

	@Test
	@DisplayName("quand la vitesse change, seule la nouvelle continue")
	void onlyTheRequestedTierGoesOn() {
		var orders = SoundRules.ordersFor(List.of(Sounds.JOYFUL_JUNGLE_2));

		assertThat(orders.stopped()).contains(Sounds.JOYFUL_JUNGLE_1).doesNotContain(Sounds.JOYFUL_JUNGLE_2);
		assertThat(orders.played()).containsExactly(Sounds.JOYFUL_JUNGLE_2);
	}

	@Test
	@DisplayName("ni la mort ni les jingles ne laissent partir une musique de niveau")
	void noLevelMusicOverDeathOrTunes() {
		for (var sound : List.of(Sounds.LADYBUG_IS_DYING, Sounds.GAME_BEGIN_LEVEL, Sounds.LADYBUG_INTERMISSION)) {
			assertThat(SoundRules.ordersFor(List.of(sound, Sounds.JOYFUL_JUNGLE_1)).played()).containsExactly(sound);
		}
	}

	@Test
	@DisplayName("la musique ne se fait discrète que quand les fantômes sont apeurés")
	void musicIsDuckedOnlyWhileGhostsAreScared() {
		assertThat(SoundRules.ordersFor(List.of(Sounds.GHOST_SCARED)).musicDucked()).isTrue();
		assertThat(SoundRules.ordersFor(List.of(Sounds.LADYBUG_CHOMP)).musicDucked()).isFalse();
	}

	@Test
	@DisplayName("la mort de Ladybug coupe tous les sons, puis se fait entendre")
	void dyingStopsEverything() {
		var orders = SoundRules.ordersFor(List.of(Sounds.LADYBUG_IS_DYING));

		assertThat(orders.stopped()).containsExactlyInAnyOrder(Sounds.values());
		assertThat(orders.played()).containsExactly(Sounds.LADYBUG_IS_DYING);
	}

	@Test
	@DisplayName("les musiques de début et de fin de niveau coupent tout sauf elles-mêmes")
	void levelTunesArePlayedAlone() {
		for (var tune : List.of(Sounds.GAME_BEGIN_LEVEL, Sounds.LADYBUG_INTERMISSION)) {
			assertThat(SoundRules.ordersFor(List.of(tune)).stopped()).hasSize(Sounds.values().length - 1)
			        .doesNotContain(tune);
		}
	}
}
