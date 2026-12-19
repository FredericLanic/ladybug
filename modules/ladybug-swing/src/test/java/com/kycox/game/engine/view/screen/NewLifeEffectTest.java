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
package com.kycox.game.engine.view.screen;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * D25 : l'effet « vie gagnée » (murs dorés qui clignotent, texte « +1 VIE ») est
 * lancé à la réception de la photo du battement, et dure le temps du son,
 * compté en battements.
 */
class NewLifeEffectTest {
	/** 400 ms, soit 10 battements de 40 ms. */
	private static final long SOUND_DURATION = 400;

	private final NewLifeEffect effect = new NewLifeEffect();

	@BeforeEach
	void setDuration() {
		effect.setDuration(SOUND_DURATION);
	}

	private void beat(boolean newLife) {
		effect.beat(newLife);
	}

	@Test
	@DisplayName("sans vie gagnée, pas d'effet")
	void noEffectWithoutNewLife() {
		beat(false);
		assertThat(effect.isOn()).isFalse();
	}

	@Test
	@DisplayName("un seul battement « vie gagnée » suffit, même si la fenêtre n'est pas redessinée entre-temps")
	void aSingleBeatStartsTheEffect() {
		beat(true);
		assertThat(effect.isOn()).isTrue();
	}

	@Test
	@DisplayName("l'effet dure le temps du son (10 battements), puis s'arrête")
	void theEffectLastsTheSoundDuration() {
		beat(true);
		for (var i = 0; i < 9; i++) {
			beat(false);
			assertThat(effect.isOn()).as("battement %d après la vie gagnée", i + 1).isTrue();
		}
		beat(false);
		assertThat(effect.isOn()).isFalse();
	}

	@Test
	@DisplayName("les murs clignotent : 4 battements dorés, 4 normaux, et ainsi de suite")
	void theWallsBlinkEveryFourBeats() {
		beat(true);
		var highlights = new StringBuilder(effect.isWallHighlightOn() ? "X" : ".");
		for (var i = 0; i < 9; i++) {
			beat(false);
			highlights.append(effect.isWallHighlightOn() ? "X" : ".");
		}
		assertThat(highlights).hasToString("XXXX....XX");
		beat(false);
		assertThat(effect.isWallHighlightOn()).isFalse();
	}

	@Test
	@DisplayName("une nouvelle vie pendant l'effet le relance pour toute sa durée")
	void aNewLifeDuringTheEffectRestartsIt() {
		beat(true);
		for (var i = 0; i < 5; i++) {
			beat(false);
		}
		beat(true);
		for (var i = 0; i < 9; i++) {
			beat(false);
		}
		assertThat(effect.isOn()).isTrue();
	}
}
