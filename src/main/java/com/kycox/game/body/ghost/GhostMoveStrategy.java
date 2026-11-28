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
package com.kycox.game.body.ghost;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.ghost.GhostBehaviour;
import com.kycox.game.engine.maze.Maze;

/**
 * Façon dont un fantôme normal, sensible à Ladybug, choisit où aller (étape 6.1).
 * <p>
 * Une stratégie ne décide que de la destination : elle appelle ensuite le
 * déplacement du fantôme. Les états du fantôme (normal, effrayé, mangé) restent
 * gérés par {@link Ghost}.
 */
public interface GhostMoveStrategy {

	/**
	 * Déplace le fantôme d'un battement.
	 *
	 * @param ghost   le fantôme à déplacer
	 * @param ladybug Ladybug, dont la position peut servir de cible
	 * @param maze    le labyrinthe
	 */
	void move(Ghost ghost, Ladybug ladybug, Maze maze);

	/**
	 * Stratégie correspondant à l'ancienne propriété {@code behaviour} du XML,
	 * conservée comme raccourci.
	 */
	static GhostMoveStrategy of(GhostBehaviour behaviour) {
		return switch (behaviour) {
			case AGGRESSIVE -> new ChaseStrategy();
			case SMART -> new AmbushStrategy();
			case CALM -> new WanderStrategy();
		};
	}
}
