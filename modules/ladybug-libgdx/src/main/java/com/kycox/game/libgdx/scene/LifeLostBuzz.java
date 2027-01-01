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

import java.util.List;

import com.kycox.game.constant.sounds.Sounds;

/**
 * Fait vibrer l'appareil une fois par vie perdue. La photo peut demander le son de la mort plusieurs
 * battements de suite : seul le premier compte. Le bouton muet n'y change rien.
 */
final class LifeLostBuzz {
	private Vibration vibration = Vibration.none();
	private boolean dying;

	void vibrateWith(Vibration connected) {
		vibration = connected;
	}

	void receive(List<Sounds> requested) {
		var nowDying = requested.contains(Sounds.LADYBUG_IS_DYING);
		if (nowDying && !dying) {
			vibration.buzz();
		}
		dying = nowDying;
	}
}
