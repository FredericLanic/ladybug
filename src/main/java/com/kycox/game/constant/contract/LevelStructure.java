/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.constant.contract;

import com.kycox.game.tools.Position;
import java.util.List;
import java.util.Map;

import com.kycox.game.engine.maze.ScreenBlock;

public interface LevelStructure {
	Position getGhostRegenerateBlockPoint();

	Position getInitLadybugBlockPos();

	List<ScreenBlock> getLstBlocks();

	int getNbrBlocksByLine();

	int getNbrLines();

	int getNbrMegaPoints();

	Map<Position, Position> getTeleportPoints();

	/** Les cases des zones cachées (« chemins cachés ») ; aucune par défaut. */
	default java.util.Set<Position> getHiddenCells() {
		return java.util.Set.of();
	}

	/** Les portes du niveau (cases fermées au départ, étape 7 bis.1) ; aucune par défaut. */
	default List<Position> getDoors() {
		return List.of();
	}
}