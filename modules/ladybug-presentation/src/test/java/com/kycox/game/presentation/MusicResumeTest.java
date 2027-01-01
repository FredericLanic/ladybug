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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.Sounds;

class MusicResumeTest {

	@Test
	@DisplayName("les vitesses d'un morceau reprennent au même endroit, un autre morceau au début")
	void onlyTheSameTrackGoesOn() {
		var resume = new MusicResume();
		assertThat(resume.shareFor(Sounds.JOYFUL_JUNGLE_1)).isZero();

		resume.remember(Sounds.JOYFUL_JUNGLE_1, 0.25);

		assertThat(resume.shareFor(Sounds.JOYFUL_JUNGLE_2)).isEqualTo(0.25);
		assertThat(resume.shareFor(Sounds.PURE_RACEWAY_1)).isZero();
	}
}
