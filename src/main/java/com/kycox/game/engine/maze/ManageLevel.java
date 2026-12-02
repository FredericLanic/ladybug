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
package com.kycox.game.engine.maze;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.tools.Utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Donne au jeu le niveau à jouer selon son numéro (à partir de 1).
 *
 * <p>Les niveaux viennent de {@code LevelsConfiguration}, qui les lit dans les
 * fichiers {@code levels/level-N.txt}. Au-delà du dernier numéro (la partie
 * continue après le dernier niveau), deux cas :
 * <ul>
 * <li>si un « inventeur » de niveaux est fourni (étape 7F-3), il fabrique le
 * niveau à partir de son numéro, donc toujours le même pour un numéro donné ;
 * le résultat est gardé pour ne pas être recalculé à chaque vie perdue ;</li>
 * <li>sinon, on tire au hasard un des niveaux déjà connus.</li>
 * </ul>
 */
public final class ManageLevel {
	private final List<LevelStructure> levels;
	private final IntFunction<LevelStructure> inventor;
	private final Map<Integer, LevelStructure> inventedLevels = new HashMap<>();

	/** Sans inventeur : après le dernier niveau, on rejoue un niveau au hasard. */
	public ManageLevel(List<LevelStructure> levels) {
		this(levels, null);
	}

	/**
	 * @param levels   les niveaux des fichiers, dans l'ordre
	 * @param inventor fabrique le niveau d'un numéro au-delà du dernier fichier ; {@code null} pour rejouer au hasard
	 */
	public ManageLevel(List<LevelStructure> levels, IntFunction<LevelStructure> inventor) {
		this.levels = levels;
		this.inventor = inventor;
	}

	/**
	 * @param i numéro du niveau, à partir de 1 ; au-delà du dernier niveau, un niveau
	 *          inventé (ou tiré au hasard sans inventeur)
	 */
	public LevelStructure getLevel(int i) {
		if (i <= levels.size()) {
			return levels.get(i - 1);
		}
		if (inventor != null) {
			return inventedLevels.computeIfAbsent(i, inventor::apply);
		}
		return levels.get(Utils.generateRandomInt(levels.size()));
	}
}
