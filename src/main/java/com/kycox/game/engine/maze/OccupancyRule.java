package com.kycox.game.engine.maze;

/**
 * Que faire quand un mur doit se fermer sur une case où se trouve un personnage
 * (patron Strategy, étape 7 bis.0). Ouvrir un mur n'est jamais un problème : la
 * règle ne s'applique qu'à une fermeture.
 */
@FunctionalInterface
public interface OccupancyRule {
	/** Décision prise pour un changement. */
	enum Decision {
		/** On applique le changement maintenant. */
		APPLY,
		/** On le reporte : il sera retenté plus tard. */
		POSTPONE,
		/** On l'abandonne. */
		CANCEL
	}

	/**
	 * @param change   le changement dû
	 * @param occupied vrai si un personnage (Ladybug ou fantôme) est sur la case
	 */
	Decision decide(MazeChange change, boolean occupied);

	/** Règle par défaut : le mur attend que la case soit libre. */
	static OccupancyRule waitUntilFree() {
		return (change, occupied) -> change.wall() && occupied ? Decision.POSTPONE : Decision.APPLY;
	}

	/** Variante : si la case est occupée, la fermeture est abandonnée. */
	static OccupancyRule cancelIfOccupied() {
		return (change, occupied) -> change.wall() && occupied ? Decision.CANCEL : Decision.APPLY;
	}
}
