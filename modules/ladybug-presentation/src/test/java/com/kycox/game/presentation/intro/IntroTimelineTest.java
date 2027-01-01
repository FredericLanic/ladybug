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
package com.kycox.game.presentation.intro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IntroTimelineTest {
	private static final double TINY = 1e-6;

	@Test
	@DisplayName("Au début, tout est hors de la scène et l'image n'est pas assombrie")
	void everythingStartsOffStage() {
		assertThat(IntroTimeline.halvesGap(0)).isGreaterThan(1000);
		assertThat(IntroTimeline.wordsGap(0)).isGreaterThan(1000);
		assertThat(IntroTimeline.bladeSize(0)).isZero();
		assertThat(IntroTimeline.darkness(0)).isZero();
	}

	@Test
	@DisplayName("Les moitiés se touchent, reculent un peu sous le choc, puis se referment")
	void halvesMeetRecoilAndClose() {
		assertThat(IntroTimeline.halvesGap(600)).isCloseTo(0, within(TINY));
		assertThat(IntroTimeline.halvesGap(725)).isBetween(10.0, 20.0);
		assertThat(IntroTimeline.halvesGap(850)).isCloseTo(0, within(TINY));
	}

	@Test
	@DisplayName("Le logo et le nom sont en place avant l'entrée de Ladybug")
	void theLogoIsReadyForLadybug() {
		var entrance = IntroTimeline.LADYBUG_ENTERS;

		assertThat(IntroTimeline.halvesGap(entrance)).isCloseTo(0, within(TINY));
		assertThat(IntroTimeline.wordsGap(entrance)).isCloseTo(0, within(TINY));
		assertThat(IntroTimeline.bladeSize(entrance)).isEqualTo(1);
	}

	@Test
	@DisplayName("L'image finit toute noire, et l'intro s'arrête là")
	void itEndsInTheDark() {
		assertThat(IntroTimeline.darkness(IntroTimeline.END - 200)).isCloseTo(0.5, within(TINY));
		assertThat(IntroTimeline.darkness(IntroTimeline.END)).isEqualTo(1);
		assertThat(IntroTimeline.isOver(IntroTimeline.END - 1)).isFalse();
		assertThat(IntroTimeline.isOver(IntroTimeline.END)).isTrue();
	}
}
