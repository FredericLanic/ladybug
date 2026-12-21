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
package com.kycox.game.menu;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.kycox.game.menu.ClickZones.Bounds;

/** Les zones de la souris : ce qui est sous le point, et ce que cela déclenche. */
class ClickZonesTest {
	private final ClickZones zones = new ClickZones();
	private final List<String> events = new ArrayList<>();

	private void add(Bounds bounds, String name) {
		zones.add(bounds, () -> events.add("survol " + name), () -> events.add("clic " + name));
	}

	@Test
	void aPointInsideAZoneTriggersItsHoverAndItsClick() {
		add(new Bounds(10, 20, 100, 40), "A");

		assertThat(zones.hover(10, 20)).isTrue();
		assertThat(zones.click(109, 59)).isTrue();

		assertThat(events).containsExactly("survol A", "clic A");
	}

	@Test
	void aPointOutsideEveryZoneTriggersNothing() {
		add(new Bounds(10, 20, 100, 40), "A");

		assertThat(zones.hover(9, 20)).isFalse();
		assertThat(zones.hover(10, 19)).isFalse();
		assertThat(zones.click(110, 30)).isFalse();
		assertThat(zones.click(50, 60)).isFalse();

		assertThat(events).isEmpty();
	}

	@Test
	void theLastDeclaredZoneIsOnTop() {
		add(new Bounds(0, 0, 100, 100), "dessous");
		add(new Bounds(40, 40, 20, 20), "dessus");

		zones.click(50, 50);
		zones.click(10, 10);

		assertThat(events).containsExactly("clic dessus", "clic dessous");
	}

	@Test
	void clearingForgetsEveryZone() {
		add(new Bounds(0, 0, 100, 100), "A");

		zones.clear();

		assertThat(zones.click(50, 50)).isFalse();
		assertThat(events).isEmpty();
	}
}
