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
package com.kycox.game.engine.view.intro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LogoLetterTest {

	@Test
	@DisplayName("Les lettres se suivent de gauche à droite")
	void lettersAreInReadingOrder() {
		assertThat(LogoLetter.values()).extracting(letter -> letter.pressedBy(0).getBounds2D().getCenterX()).isSorted();
	}

	@Test
	@DisplayName("Le « i » écrasé garde sa base et perd de la hauteur")
	void theIIsCrushedOnItsBase() {
		var atRest = LogoLetter.I.pressedBy(0).getBounds2D();
		var crushed = LogoLetter.I.pressedBy(1).getBounds2D();

		assertThat(crushed.getMaxY()).isCloseTo(atRest.getMaxY(), within(0.01));
		assertThat(crushed.getHeight()).isCloseTo(atRest.getHeight() * 0.55, within(0.01));
		assertThat(LogoLetter.I.dip(1)).isCloseTo(crushed.getMinY() - atRest.getMinY(), within(0.01));
	}

	@Test
	@DisplayName("Une autre lettre s'enfonce sans se déformer")
	void otherLettersSink() {
		var atRest = LogoLetter.K.pressedBy(0).getBounds2D();
		var pressed = LogoLetter.K.pressedBy(1).getBounds2D();

		assertThat(pressed.getHeight()).isCloseTo(atRest.getHeight(), within(0.01));
		assertThat(pressed.getMinY() - atRest.getMinY()).isCloseTo(LogoLetter.K.dip(1), within(0.01)).isPositive();
	}
}
