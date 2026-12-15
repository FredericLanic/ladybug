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
package com.kycox.game.maze.path;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Les distances, en nombre de cases, de chaque case du labyrinthe à une case de
 * départ (tranche 5 des Ladybug multiples).
 *
 * <p>Un parcours en largeur : chaque case n'est vue qu'une fois, donc le coût est
 * proportionnel au nombre de cases, et un seul calcul sert à tous ceux qui visent
 * la même cible. Les murs et les portes fermées sont ceux des bordures des
 * cases.</p>
 *
 * <p>Quand deux chemins ont la même longueur, l'ordre des voisins est fixe :
 * haut, gauche, droite, bas. Les tunnels de téléportation sont une option : un
 * tunnel compte pour un pas, de la case d'entrée vers sa sortie, et dans ce sens
 * seulement.</p>
 */
public final class DistanceMap {
	/** La distance d'une case qu'on ne peut pas atteindre depuis le départ. */
	public static final int UNREACHABLE = -1;

	private final int width;
	private final int height;
	private final Position start;
	private final int[] distances;
	private final List<ScreenBlock> blocks;

	private DistanceMap(Position start, int width, int height, int[] distances, List<ScreenBlock> blocks) {
		this.start = start;
		this.width = width;
		this.height = height;
		this.distances = distances;
		this.blocks = blocks;
	}

	/**
	 * Calcule les distances depuis une case.
	 *
	 * @param start       la case de départ, en coordonnées de case ; hors du
	 *                    labyrinthe, aucune case n'est atteignable
	 * @param withTunnels vrai pour prendre aussi les tunnels de téléportation
	 */
	public static DistanceMap from(Position start, Maze maze, boolean withTunnels) {
		var width = maze.getCurrentLevel().getNbrBlocksByLine();
		var height = maze.getNbrLines();
		var distances = new int[width * height];
		Arrays.fill(distances, UNREACHABLE);
		var map = new DistanceMap(start, width, height, distances, maze.getScreenBlocks());
		if (map.contains(start)) {
			map.search(start, withTunnels);
		}
		return map;
	}

	/**
	 * @return le nombre de cases à parcourir depuis le départ, ou
	 *         {@link #UNREACHABLE} si la case est hors du labyrinthe ou
	 *         inatteignable (zone fermée par une porte)
	 */
	public int distanceTo(Position cell) {
		return contains(cell) ? distances[index(cell.x(), cell.y())] : UNREACHABLE;
	}

	public boolean isReachable(Position cell) {
		return distanceTo(cell) != UNREACHABLE;
	}

	/**
	 * La direction du premier pas pour aller de cette case vers la case de départ
	 * : le premier voisin ouvert, dans l'ordre haut, gauche, droite, bas, qui en
	 * est plus proche d'un pas. Les tunnels ne comptent pas ici.
	 *
	 * @return la direction (un vecteur d'une case), ou {@link GameMainConstants#POINT_ZERO}
	 *         sur la case de départ, hors du labyrinthe, si la case est
	 *         inatteignable ou n'est atteinte que par un tunnel
	 */
	public Position directionTowardStart(Position cell) {
		var distance = distanceTo(cell);
		if (distance <= 0) {
			return GameMainConstants.POINT_ZERO;
		}
		var block = blocks.get(index(cell.x(), cell.y()));
		if (!block.isBorderUp() && distanceTo(cell.translate(0, -1)) == distance - 1) {
			return GameMainConstants.POINT_UP;
		}
		if (!block.isBorderLeft() && distanceTo(cell.translate(-1, 0)) == distance - 1) {
			return GameMainConstants.POINT_LEFT;
		}
		if (!block.isBorderRight() && distanceTo(cell.translate(1, 0)) == distance - 1) {
			return GameMainConstants.POINT_RIGHT;
		}
		if (!block.isBorderDown() && distanceTo(cell.translate(0, 1)) == distance - 1) {
			return GameMainConstants.POINT_DOWN;
		}
		return GameMainConstants.POINT_ZERO;
	}

	/**
	 * La case atteignable la plus proche du départ (hors le départ lui-même) qui
	 * satisfait la condition. À égale distance, la première dans l'ordre du
	 * labyrinthe (ligne par ligne) : le résultat ne dépend d'aucun hasard.
	 *
	 * @param wanted la condition sur la case, en coordonnées de case
	 * @return la case, ou rien si aucune case atteignable ne convient
	 */
	public Optional<Position> nearest(Predicate<Position> wanted) {
		var bestDistance = Integer.MAX_VALUE;
		Position best = null;
		for (var i = 0; i < distances.length; i++) {
			if (distances[i] > 0 && distances[i] < bestDistance) {
				var cell = new Position(i % width, i / width);
				if (wanted.test(cell)) {
					bestDistance = distances[i];
					best = cell;
				}
			}
		}
		return Optional.ofNullable(best);
	}

	/**
	 * La direction du premier pas pour aller de la case de départ vers cette case,
	 * par un plus court chemin : on remonte le chemin depuis la cible jusqu'à la
	 * case voisine du départ. Les tunnels sont suivis quand la carte les compte,
	 * mais le premier pas, lui, doit être un pas ordinaire.
	 *
	 * @return la direction (un vecteur d'une case), ou {@link GameMainConstants#POINT_ZERO}
	 *         si la cible est le départ, hors du labyrinthe ou inatteignable, ou si le
	 *         premier pas est un tunnel
	 */
	public Position firstStepTo(Position target) {
		var cell = target;
		var distance = distanceTo(cell);
		if (distance <= 0) {
			return GameMainConstants.POINT_ZERO;
		}
		while (distance > 1) {
			cell = previousCell(cell, distance);
			if (cell == null) {
				return GameMainConstants.POINT_ZERO;
			}
			distance--;
		}
		var step = new Position(cell.x() - start.x(), cell.y() - start.y());
		return Math.abs(step.x()) + Math.abs(step.y()) == 1 ? step : GameMainConstants.POINT_ZERO;
	}

	/** Une case d'où l'on arrive à celle-ci en un pas, une unité plus près du départ ; l'ordre des voisins est fixe, les tunnels viennent en dernier. */
	private Position previousCell(Position cell, int distance) {
		var up = cell.translate(0, -1);
		if (distanceTo(up) == distance - 1 && !blocks.get(index(up.x(), up.y())).isBorderDown()) {
			return up;
		}
		var left = cell.translate(-1, 0);
		if (distanceTo(left) == distance - 1 && !blocks.get(index(left.x(), left.y())).isBorderRight()) {
			return left;
		}
		var right = cell.translate(1, 0);
		if (distanceTo(right) == distance - 1 && !blocks.get(index(right.x(), right.y())).isBorderLeft()) {
			return right;
		}
		var down = cell.translate(0, 1);
		if (distanceTo(down) == distance - 1 && !blocks.get(index(down.x(), down.y())).isBorderUp()) {
			return down;
		}
		for (var i = 0; i < blocks.size(); i++) {
			var block = blocks.get(i);
			if (distances[i] == distance - 1 && block.isTeleportation() && cell.equals(block.getDestinationPoint())) {
				return new Position(i % width, i / width);
			}
		}
		return null;
	}

	private boolean contains(Position cell) {
		return cell.x() >= 0 && cell.x() < width && cell.y() >= 0 && cell.y() < height;
	}

	private int index(int x, int y) {
		return x + y * width;
	}

	private void search(Position start, boolean withTunnels) {
		var queue = new int[distances.length];
		var head = 0;
		var tail = 0;
		var first = index(start.x(), start.y());
		distances[first] = 0;
		queue[tail++] = first;
		while (head < tail) {
			var current = queue[head++];
			var block = blocks.get(current);
			var x = current % width;
			var y = current / width;
			if (!block.isBorderUp()) {
				tail = visit(x, y - 1, current, queue, tail);
			}
			if (!block.isBorderLeft()) {
				tail = visit(x - 1, y, current, queue, tail);
			}
			if (!block.isBorderRight()) {
				tail = visit(x + 1, y, current, queue, tail);
			}
			if (!block.isBorderDown()) {
				tail = visit(x, y + 1, current, queue, tail);
			}
			if (withTunnels && block.isTeleportation() && contains(block.getDestinationPoint())) {
				var exit = block.getDestinationPoint();
				tail = visit(exit.x(), exit.y(), current, queue, tail);
			}
		}
	}

	/** Note la distance d'une case vue pour la première fois et la met en file ; rend la nouvelle fin de file. */
	private int visit(int x, int y, int from, int[] queue, int tail) {
		if (x < 0 || x >= width || y < 0 || y >= height) {
			return tail;
		}
		var next = index(x, y);
		if (distances[next] != UNREACHABLE) {
			return tail;
		}
		distances[next] = distances[from] + 1;
		queue[tail] = next;
		return tail + 1;
	}
}
