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

import java.util.Optional;

/**
 * Un nombre réglé par « − » et « + ». Un signe sans action est grisé.
 *
 * @param value    le nombre montré
 * @param decrease ce que fait « − », s'il peut servir
 * @param increase ce que fait « + », s'il peut servir
 */
record Counter(int value, Optional<Runnable> decrease, Optional<Runnable> increase) {
	/** L'action d'un signe, seulement quand il peut servir. */
	static Optional<Runnable> when(boolean useful, Runnable action) {
		return useful ? Optional.of(action) : Optional.empty();
	}
}
