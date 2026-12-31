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
import java.util.Optional;

import com.kycox.game.tools.Position;

/** Une façon de diriger au doigt. Les points sont dans les pixels du jeu, l'axe vertical vers le bas. */
interface TouchControl {

	/** Le doigt se pose ; rend la direction qu'il demande, s'il en demande une. */
	Optional<Position> press(Point at);

	/** Le doigt glisse sans se lever. */
	Optional<Position> drag(Point at);

	/** Le doigt se lève, ou son geste est abandonné. */
	void release();

	/** Ce que la commande montre à l'écran. */
	default List<Stroke> drawing() {
		return List.of();
	}
}
