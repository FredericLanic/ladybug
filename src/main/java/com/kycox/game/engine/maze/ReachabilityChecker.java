package com.kycox.game.engine.maze;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.kycox.game.tools.Position;

/**
 * Dit si Ladybug peut encore atteindre toutes les gommes d'un labyrinthe
 * (étape 7 bis.0). Sert de garde-fou avant tout changement de mur : un changement
 * qui enfermerait une gomme est refusé.
 *
 * <p>C'est un parcours en largeur depuis la case de départ, en quatre directions,
 * sans traverser les murs. Les téléporteurs sont des raccourcis à sens unique
 * (case d'entrée → case de sortie). La classe ne connaît pas {@link Maze} : elle
 * travaille sur une grille et un test « est-ce un mur ? », donc elle se teste seule.</p>
 */
public final class ReachabilityChecker {
	private static final List<Position> STEPS = List.of(new Position(-1, 0), new Position(1, 0), new Position(0, -1),
	        new Position(0, 1));

	private final int width;
	private final int height;
	private final Map<Position, Position> teleports;

	/**
	 * @param width     nombre de colonnes de la grille
	 * @param height    nombre de lignes de la grille
	 * @param teleports raccourcis (entrée → sortie), éventuellement vide
	 */
	public ReachabilityChecker(int width, int height, Map<Position, Position> teleports) {
		this.width = width;
		this.height = height;
		this.teleports = Map.copyOf(teleports);
	}

	/**
	 * Les cases accessibles depuis {@code start}.
	 *
	 * @param isWall dit si une case est un mur
	 * @param start  case de départ (vide si c'est un mur ou si elle est hors grille)
	 */
	public Set<Position> reachableFrom(Position start, Predicate<Position> isWall) {
		var seen = new HashSet<Position>();
		if (!isFree(start, isWall)) {
			return seen;
		}
		var queue = new ArrayDeque<Position>();
		seen.add(start);
		queue.add(start);
		while (!queue.isEmpty()) {
			var current = queue.poll();
			for (var step : STEPS) {
				visit(new Position(current.x() + step.x(), current.y() + step.y()), isWall, seen, queue);
			}
			var exit = teleports.get(current);
			if (exit != null) {
				visit(exit, isWall, seen, queue);
			}
		}
		return seen;
	}

	/** Vrai si toutes les gommes de {@code points} sont accessibles depuis {@code start}. */
	public boolean allReachable(Position start, Collection<Position> points, Predicate<Position> isWall) {
		return reachableFrom(start, isWall).containsAll(points);
	}

	private void visit(Position next, Predicate<Position> isWall, Set<Position> seen, ArrayDeque<Position> queue) {
		if (isFree(next, isWall) && seen.add(next)) {
			queue.add(next);
		}
	}

	private boolean isFree(Position p, Predicate<Position> isWall) {
		return p.x() >= 0 && p.x() < width && p.y() >= 0 && p.y() < height && !isWall.test(p);
	}
}
