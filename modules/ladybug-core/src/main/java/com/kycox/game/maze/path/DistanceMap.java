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
	private final int[] distances;
	private final List<ScreenBlock> blocks;

	private DistanceMap(int width, int height, int[] distances, List<ScreenBlock> blocks) {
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
		var map = new DistanceMap(width, height, distances, maze.getScreenBlocks());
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
