package com.kycox.game.engine.maze;

import java.util.Collection;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * La porte s'ouvre quand un personnage à pouvoir passe à {@code radius} cases
 * ou moins <b>à vol d'oiseau</b>, et se referme dès qu'il s'est éloigné. Les murs
 * ne comptent pas : un personnage dans un couloir voisin, séparé de la porte par un
 * seul mur, l'ouvre aussi. La distance est mesurée en pixels, entre la porte et le
 * personnage, pour que l'ouverture suive son déplacement sans à-coups.
 */
public final class ProximityTrigger implements DoorTrigger {
	/** Rayon par défaut, en cases. */
	public static final double DEFAULT_RADIUS = 1.75;

	private final double radius;

	/**
	 * @param radius distance d'ouverture à vol d'oiseau, en cases, strictement positive
	 */
	public ProximityTrigger(double radius) {
		if (radius <= 0) {
			throw new IllegalArgumentException("Le rayon d'ouverture doit être positif : " + radius);
		}
		this.radius = radius;
	}

	@Override
	public boolean wantsOpen(Position door, Collection<Position> bearers) {
		var doorPixels = Utils.convertBlockPointToGraphicPoint(door);
		var maxDistance = radius * GameMainConstants.BLOCK_SIZE;
		return bearers.stream().anyMatch(b -> Math.hypot(b.x() - doorPixels.x(), b.y() - doorPixels.y()) <= maxDistance);
	}
}
