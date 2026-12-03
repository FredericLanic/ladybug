package com.kycox.game.engine.maze;

import java.util.Collection;

import com.kycox.game.tools.Position;

/**
 * Ce qui décide qu'une porte doit être ouverte (patron Strategy, étape 7 bis.1).
 * La porte ne sait pas pourquoi elle s'ouvre : proximité d'un personnage à
 * pouvoir aujourd'hui, minuterie ou touche demain, sans toucher au reste.
 */
@FunctionalInterface
public interface DoorTrigger {
	/**
	 * @param door    case de la porte (coordonnées de bloc)
	 * @param bearers positions en pixels des personnages qui ont le pouvoir d'ouvrir les portes à ce niveau
	 * @return vrai si la porte doit être ouverte maintenant
	 */
	boolean wantsOpen(Position door, Collection<Position> bearers);

	/**
	 * @param door    case de la porte (coordonnées de bloc)
	 * @param bearers positions en pixels des personnages à pouvoir
	 * @return vrai si un personnage à pouvoir s'approche : la porte le signale en clignotant. Jamais par défaut.
	 */
	default boolean isApproached(Position door, Collection<Position> bearers) {
		return false;
	}
}
