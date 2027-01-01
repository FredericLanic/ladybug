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
package com.kycox.game.libgdx.scene;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.presentation.intro.IntroTimeline;

class IntroFramesTest {

	@Test
	@DisplayName("Au début : ni bleu, ni pièce centrale, ni Ladybug, le logo hors de la scène")
	void itStartsEmpty() {
		var frame = IntroFrames.at(0);

		assertThat(frame.trail()).isEmpty();
		assertThat(frame.ladybug()).isEmpty();
		assertThat(frame.shapes()).hasSize(13);
		assertThat(frame.darkness()).isZero();
		assertThat(frame.shapes().get(0).contours().get(0).get(0).x()).isLessThan(0);
	}

	@Test
	@DisplayName("Dans le logo, Ladybug est ronde et le bleu la suit")
	void ladybugLeavesABlueTrail() {
		var frame = IntroFrames.at(3000);

		assertThat(frame.shapes()).hasSize(14);
		assertThat(frame.trail()).isNotEmpty();
		var ladybug = frame.ladybug().orElseThrow();
		assertThat(ladybug.picture()).startsWith("ladybug/blue/ladybug");
		assertThat(ladybug.width()).isEqualTo(ladybug.height());
	}

	@Test
	@DisplayName("Sur une lettre, elle s'aplatit ; à la fin, tout est noir")
	void sheSquashesThenEverythingDarkens() {
		var squashed = IntroFrames.at(4230).ladybug().orElseThrow();

		assertThat(squashed.width()).isGreaterThan(squashed.height());
		assertThat(IntroFrames.at(IntroTimeline.END).darkness()).isEqualTo(1);
		assertThat(IntroFrames.isOver(IntroTimeline.END)).isTrue();
	}
}
