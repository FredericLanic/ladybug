package com.kycox.game.engine.maze;

import java.util.Collection;

import com.kycox.game.tools.Position;

/**
 * La porte s'ouvre quand un personnage à pouvoir se trouve à {@code radius} cases
 * ou moins (distance en nombre de cases, sans diagonale), et se referme dès qu'il
 * s'est éloigné.
 */
public final class ProximityTrigger implements DoorTrigger {
	/** Rayon par défaut, en cases. */
	public static final int DEFAULT_RADIUS = 2;

	private final int radius;

	public ProximityTrigger(int radius) {
		if (radius < 1) {
			throw new IllegalArgumentException("Le rayon d'ouverture doit valoir au moins 1 : " + radius);
		}
		this.radius = radius;
	}

	@Override
	public boolean wantsOpen(Position door, Collection<Position> bearers) {
		return bearers.stream().anyMatch(b -> Math.abs(b.x() - door.x()) + Math.abs(b.y() - door.y()) <= radius);
	}
}
