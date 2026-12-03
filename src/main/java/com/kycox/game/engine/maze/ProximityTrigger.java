package com.kycox.game.engine.maze;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import com.kycox.game.tools.Position;

/**
 * La porte s'ouvre quand un personnage à pouvoir peut l'atteindre en {@code radius}
 * pas ou moins <b>en suivant les couloirs</b>, et se referme dès qu'il s'est
 * éloigné. La distance ne traverse pas les murs : un personnage de l'autre côté
 * d'un mur, même tout proche à vol d'oiseau, n'ouvre pas la porte.
 */
public final class ProximityTrigger implements DoorTrigger {
	private static final int[][] DIRECTIONS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
	/** Rayon par défaut, en cases de couloir. */
	public static final int DEFAULT_RADIUS = 2;

	private final int radius;
	private final Predicate<Position> isPassable;

	/**
	 * @param radius     nombre de pas de couloir, au moins 1
	 * @param isPassable dit si une case est libre (pas un mur) ; la case de la porte elle-même n'a pas à l'être
	 */
	public ProximityTrigger(int radius, Predicate<Position> isPassable) {
		if (radius < 1) {
			throw new IllegalArgumentException("Le rayon d'ouverture doit valoir au moins 1 : " + radius);
		}
		this.radius = radius;
		this.isPassable = isPassable;
	}

	@Override
	public boolean wantsOpen(Position door, Collection<Position> bearers) {
		if (bearers.isEmpty()) {
			return false;
		}
		Set<Position> reached = new HashSet<>();
		var frontier = new ArrayDeque<Position>();
		reached.add(door);
		frontier.add(door);
		for (var step = 0; step < radius && !frontier.isEmpty(); step++) {
			var next = new ArrayDeque<Position>();
			for (var cell : frontier) {
				for (var d : DIRECTIONS) {
					var neighbour = cell.translate(d[0], d[1]);
					if (isPassable.test(neighbour) && reached.add(neighbour)) {
						next.add(neighbour);
					}
				}
			}
			frontier = next;
		}
		return bearers.stream().anyMatch(reached::contains);
	}
}
