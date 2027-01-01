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

import com.badlogic.gdx.Preferences;
import com.kycox.game.libgdx.scene.MutePreference;

/** Le choix « muet », enregistré dans les préférences libGDX. */
final class GdxMutePreference implements MutePreference {
	/** Le nom du fichier de préférences du jeu. */
	static final String PREFERENCES_NAME = "choari-ladybug";
	private static final String MUTED = "sound.muted";

	private final Preferences preferences;

	GdxMutePreference(Preferences preferences) {
		this.preferences = preferences;
	}

	@Override
	public boolean isMuted() {
		return preferences.getBoolean(MUTED, false);
	}

	@Override
	public void toggle() {
		preferences.putBoolean(MUTED, !isMuted());
		preferences.flush();
	}
}
