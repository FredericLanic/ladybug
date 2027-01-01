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

/** Le choix du joueur de couper le son ; la plate-forme le garde d'une partie à l'autre. */
public interface MutePreference {

	boolean isMuted();

	/** Passe de « avec le son » à « muet », et inversement. */
	void toggle();

	/** Un choix oublié à la fermeture. */
	static MutePreference forgetful() {
		return new MutePreference() {
			private boolean muted;

			@Override
			public boolean isMuted() {
				return muted;
			}

			@Override
			public void toggle() {
				muted = !muted;
			}
		};
	}
}
