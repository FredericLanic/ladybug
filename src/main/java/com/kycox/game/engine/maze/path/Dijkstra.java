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
import java.util.List;

import com.kycox.game.engine.maze.Maze;

import lombok.Getter;

/**
 * Algorithme Dijkstra pour trouver un plus court chemin dans un Maze
 *
 */
public class Dijkstra {
	/**
	 * Retourne une liste de point en coordonnées (unité block) pour aller du point
	 * A au point B
	 *
	 * @param maze      : jeu en cours
	 * @param startCoordinate : coordonnées de départ
	 * @param endCoordinate   : coordonnées d'arrivée
	 * @return le chemin, case de départ comprise ; liste vide s'il n'y a aucun chemin
	 */
	public static List<Position> getShorterWay(Position startCoordinate, Position endCoordinate, Maze maze) {
		var dijkstra = new Dijkstra(maze);
		dijkstra.init(startCoordinate, maze);
		// Lancement de la recherche
		dijkstra.search(startCoordinate, null, maze);
		// Récupération de l'unité final
		var idx = dijkstra.getPos(endCoordinate, maze);
		var unitDijstraEnd = dijkstra.getListUnitDijkstra().get(idx);

		// aucun chemin : la cible est dans un mur, ou dans une zone fermée par une porte
		// (7 bis.1) ; l'appelant décide quoi faire d'une liste vide
		if (!unitDijstraEnd.isReachable()) {
			return List.of();
		}
		return unitDijstraEnd.getShorterWay();
	}

	@Getter
	private List<UnitDijkstra> listUnitDijkstra;
	int nbrAccessibleBlocks;

	/**
	 * Calcul du parcours le plus court en partant de startCoordonnate (coordonnées
	 * de Block) dans un Level de ladybug IMPORTANT : On part du principe que le
	 * level a été vérifié : - tous les blocks ont les bonnes bordures
	 * INDIVIDUELLEMENT
	 *
	 * @param maze      : jeu en cours
	 */
	private Dijkstra(Maze maze) {
		// Création de la list des unités Dijkstra
		listUnitDijkstra = maze.convertToDjistraList();
	}

	/**
	 * Retourne l'index de listUnitDijkstra en fonction des coordonnées
	 *
	 * @param coordinate (unité x et y : block du genericData) /!\ intimmement lié
	 *                   au genericData
	 * @return
	 */
	private int getPos(Position coordinate, Maze maze) {
		return coordinate.x() + coordinate.y() * maze.getCurrentLevel().getNbrBlocksByLine();
	}

	/*
	 * Initialisation de Dijkstra
	 */
	private void init(Position startCoordinate, Maze maze) {
		// Initialisation du block de début
		var posStart = getPos(startCoordinate, maze);
		listUnitDijkstra.get(posStart).setDistance(0);
	}

	/**
	 * Recherche (méthode récursice)
	 *
	 * @param currentCoordinate    : coordonnées à gérer (unité x et y : block du
	 *                             genericData)
	 * @param previousUnitDijkstra
	 */
	private void search(Position currentCoordinate, UnitDijkstra previousUnitDijkstra, Maze maze) {
		// on rcupère la position
		var currentPos = getPos(currentCoordinate, maze);
		// on initialise le flag weightHasChanged
		var weightHasChanged = false;
		var currentUnitDijkstra = listUnitDijkstra.get(currentPos);
		// on pose le poids
		if (previousUnitDijkstra == null) { // toute première case
			currentUnitDijkstra.setDistance(0);
			currentUnitDijkstra.setCoordinate(currentCoordinate);
			currentUnitDijkstra.setPreviousUnitDijkstra(previousUnitDijkstra);
			weightHasChanged = true;
			// on doit faire les cases autour
		} else if (previousUnitDijkstra.getDistance() + 1 < currentUnitDijkstra.getDistance()) {
			// je pense qu'il y a une erreur dans la condition
			currentUnitDijkstra.setDistance(previousUnitDijkstra.getDistance() + 1);
			currentUnitDijkstra.setCoordinate(currentCoordinate);
			currentUnitDijkstra.setPreviousUnitDijkstra(previousUnitDijkstra);
			weightHasChanged = true;
		}
		// On récupère le Block courant
		var screenBlockCurrent = currentUnitDijkstra.getScreenBlock();
		// Définition des prochains points
		var coordinateUp = new Position(currentCoordinate.x(), currentCoordinate.y() - 1);
		var coordinateLeft = new Position(currentCoordinate.x() - 1, currentCoordinate.y());
		var coordinateRight = new Position(currentCoordinate.x() + 1, currentCoordinate.y());
		var coordinateDown = new Position(currentCoordinate.x(), currentCoordinate.y() + 1);
		// Lancement de la recherche en haut quand c'est possible
		if (weightHasChanged && !screenBlockCurrent.isBorderUp()) {
			search(coordinateUp, currentUnitDijkstra, maze);
		}
		// Lancement de la recherche à gauche quand c'est possible
		if (weightHasChanged && !screenBlockCurrent.isBorderLeft()) {
			search(coordinateLeft, currentUnitDijkstra, maze);
		}
		// Lancement de la recherche à droite quand c'est possible
		if (weightHasChanged && !screenBlockCurrent.isBorderRight()) {
			search(coordinateRight, currentUnitDijkstra, maze);
		}
		// Lancement de la recherche en bas quand c'est possible
		if (weightHasChanged && !screenBlockCurrent.isBorderDown()) {
			search(coordinateDown, currentUnitDijkstra, maze);
		}
	}
}
