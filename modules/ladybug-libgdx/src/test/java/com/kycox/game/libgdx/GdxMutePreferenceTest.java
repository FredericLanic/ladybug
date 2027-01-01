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
package com.kycox.game.libgdx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Preferences;

class GdxMutePreferenceTest {

	/** De fausses préférences qui retiennent ce qu'on y écrit. */
	private static Preferences preferences() {
		var values = new HashMap<String, Boolean>();
		var preferences = mock(Preferences.class);
		when(preferences.getBoolean(anyString(), anyBoolean()))
		        .thenAnswer(call -> values.getOrDefault(call.<String>getArgument(0), call.getArgument(1)));
		when(preferences.putBoolean(anyString(), anyBoolean())).thenAnswer(call -> {
			values.put(call.getArgument(0), call.getArgument(1));
			return preferences;
		});
		return preferences;
	}

	@Test
	@DisplayName("le son est là au départ ; le choix « muet » est écrit et retrouvé au lancement suivant")
	void theChoiceSurvivesARestart() {
		var stored = preferences();
		var preference = new GdxMutePreference(stored);
		assertThat(preference.isMuted()).isFalse();

		preference.toggle();

		verify(stored).flush();
		assertThat(new GdxMutePreference(stored).isMuted()).isTrue();
	}
}
