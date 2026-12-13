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
package com.kycox.game.testutil;

import com.kycox.game.body.ghost.Ghost;

/**
 * Fantômes de test. Depuis l'étape 6.5, Krok, Fizz, Blub et Zorg ne sont
 * plus des classes : ce sont des {@link Ghost} qui ne diffèrent que par leur nom
 * (et ce que règle le XML).
 */
public final class Ghosts {

	private Ghosts() {
	}

	/** Un fantôme portant ce nom, sans autre réglage. */
	public static Ghost named(String name) {
		var ghost = new Ghost();
		ghost.setName(name);
		return ghost;
	}
}
