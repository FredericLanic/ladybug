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
package com.kycox.game.engine.maze.path;

import com.kycox.game.tools.Position;
import java.util.ArrayList;
import java.util.List;

import com.kycox.game.engine.maze.ScreenBlock;

import lombok.Getter;
import lombok.Setter;

/**
 * Valeur unitaire lors du parcours de l'algorithme Dijkstra
 *
 */
@Setter
@Getter
public class UnitDijkstra {
	private Position coordinate;
	/**
	 * Valeurs des poids : 999_999_999 : jamais calculé à : initialisation
	 */
	private int distance;
	UnitDijkstra previousUnitDijkstra;
	ScreenBlock screenBlock;

	/**
	 * Constructeur
	 *
	 * @param screenBlock
	 */
	public UnitDijkstra(ScreenBlock screenBlock) {
		distance = 999_999_999;
		this.screenBlock = screenBlock;
		previousUnitDijkstra = null;
	}

	/** Vrai si la recherche a trouvé un chemin jusqu'à cette case (ou si c'est la case de départ). */
	public boolean isReachable() {
		return getDistance() == 0 || previousUnitDijkstra != null;
	}

	/**
	 * Détricote le résultat obtenu
	 *
	 * @return une liste de point à suivre pour aller du point A au point B (unités
	 *         GRAPHIQUE)
	 */
	public List<Position> getShorterWay() {
		List<Position> lstPoint = new ArrayList<>();
		if (getDistance() != 0) {
			lstPoint.addAll(previousUnitDijkstra.getShorterWay());
		}
		lstPoint.add(coordinate);
		return lstPoint;
	}

	/**
	 * Affichage du chemin remontant depuis cet unité
	 */
	@Override
	public String toString() {
		var toString = new StringBuilder("coord: (").append(coordinate.x()).append(",").append(coordinate.y())
		        .append(")\n");
		if (getPreviousUnitDijkstra() != null) {
			toString.append(getPreviousUnitDijkstra().toString());
		}
		return toString.toString();
	}
}
