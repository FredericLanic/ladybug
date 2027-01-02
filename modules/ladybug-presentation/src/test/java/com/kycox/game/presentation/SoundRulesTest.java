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

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kycox.game.constant.sounds.Sounds;

class SoundRulesTest {

	/** Les scénarios joués aussi par le web, dans {@code sounds.test.ts} : les règles restent les mêmes. */
	private static final String SCENARIOS = "/sound-rules.json";

	/**
	 * Deux battements de suite.
	 *
	 * @param before    les sons du premier battement
	 * @param requested les sons du second
	 * @param stopped   les sons du premier coupés par le second
	 * @param heard     les sons qu'on entend après le second
	 */
	private record Scenario(String name, List<Sounds> before, List<Sounds> requested, List<Sounds> stopped,
	        List<Sounds> heard) {
		@Override
		public String toString() {
			return name;
		}
	}

	static List<Scenario> scenarios() throws IOException {
		try (var json = SoundRulesTest.class.getResourceAsStream(SCENARIOS)) {
			return new ObjectMapper().readValue(json, new TypeReference<>() {
			});
		}
	}

	@ParameterizedTest
	@MethodSource("scenarios")
	@DisplayName("les règles d'écoute communes au bureau et au web")
	void sharedScenario(Scenario scenario) {
		var result = twoBeats(scenario.before(), scenario.requested());

		assertThat(result.stopped()).containsExactlyInAnyOrderElementsOf(scenario.stopped());
		assertThat(result.heard()).containsExactlyInAnyOrderElementsOf(scenario.heard());
	}

	private record TwoBeats(Set<Sounds> stopped, Set<Sounds> heard) {
	}

	/** Comme un lecteur de sons : joue deux battements, sans relancer un son déjà en cours. */
	private static TwoBeats twoBeats(List<Sounds> before, List<Sounds> requested) {
		var playing = SoundRules.ordersFor(before).played();
		var orders = SoundRules.ordersFor(requested);

		var stopped = new LinkedHashSet<>(playing);
		stopped.retainAll(orders.stopped());
		var heard = new LinkedHashSet<>(playing);
		heard.removeAll(stopped);
		heard.addAll(orders.played());
		return new TwoBeats(stopped, heard);
	}

	@Test
	@DisplayName("sans demande, toutes les musiques de niveau se taisent")
	void levelMusicsStopWhenNoLongerRequested() {
		var stopped = SoundRules.ordersFor(List.of()).stopped();

		assertThat(stopped).hasSize(12).contains(Sounds.JOYFUL_JUNGLE_1, Sounds.PURE_RACEWAY_4);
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
