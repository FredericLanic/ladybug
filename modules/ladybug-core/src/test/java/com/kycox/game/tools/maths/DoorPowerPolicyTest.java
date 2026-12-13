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
package com.kycox.game.tools.maths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class DoorPowerPolicyTest {
	private static final List<String> GHOSTS = List.of("Krok", "Fizz", "Blub", "Zorg");
	private final DoorPowerPolicy policy = DoorPowerPolicy.DEFAULT;

	@Test
	void nobodyHasThePowerBeforeLevel4() {
		for (var level = 1; level <= 3; level++) {
			var bearers = policy.bearersAt(level, GHOSTS);
			assertThat(bearers.ladybug()).isFalse();
			assertThat(bearers.ghosts()).isEmpty();
		}
	}

	@Test
	void onlyLadybugHasThePowerFromLevel4To8() {
		for (var level = 4; level <= 8; level++) {
			var bearers = policy.bearersAt(level, GHOSTS);
			assertThat(bearers.ladybug()).isTrue();
			assertThat(bearers.ghosts()).isEmpty();
		}
	}

	@Test
	void ghostsJoinOneMoreEveryThreeLevelsUpToAll() {
		assertThat(policy.bearersAt(9, GHOSTS).ghosts()).hasSize(1);
		assertThat(policy.bearersAt(11, GHOSTS).ghosts()).hasSize(1);
		assertThat(policy.bearersAt(12, GHOSTS).ghosts()).hasSize(2);
		assertThat(policy.bearersAt(15, GHOSTS).ghosts()).hasSize(3);
		assertThat(policy.bearersAt(18, GHOSTS).ghosts()).hasSize(4);
		assertThat(policy.bearersAt(60, GHOSTS).ghosts()).hasSize(4);
		assertThat(policy.bearersAt(60, GHOSTS).ladybug()).isTrue();
	}

	@Test
	void theDrawIsTheSameForTheSameLevelWhateverTheOrderOfTheNames() {
		var first = policy.bearersAt(10, GHOSTS);
		var again = policy.bearersAt(10, List.of("Zorg", "Blub", "Fizz", "Krok"));

		assertThat(again).isEqualTo(first);
		assertThat(GHOSTS).containsAll(first.ghosts());
	}

	@Test
	void theDrawChangesFromOneLevelToAnother() {
		var distinct = IntStream.rangeClosed(9, 11).mapToObj(l -> policy.bearersAt(l, GHOSTS).ghosts())
		        .distinct().count();

		assertThat(distinct).isGreaterThan(1);
	}

	@Test
	void noGhostMeansNoGhostPower() {
		assertThat(policy.bearersAt(20, List.of()).ghosts()).isEmpty();
	}

	@Test
	void settingsMustBeAtLeastOne() {
		assertThatThrownBy(() -> new DoorPowerPolicy(0, 9, 3)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new DoorPowerPolicy(4, 9, 0)).isInstanceOf(IllegalArgumentException.class);
	}
}
