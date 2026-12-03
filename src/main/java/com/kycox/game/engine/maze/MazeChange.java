package com.kycox.game.engine.maze;

import com.kycox.game.tools.Position;

/**
 * Un changement du labyrinthe décrit comme un objet daté (patron Command,
 * étape 7 bis.0) : « fermer la case (12,5) à t+30 s ». Celui qui décide du
 * changement (porte, mur mobile, pouvoir…) le crée ; le labyrinthe l'applique plus tard.
 *
 * @param cell     case du labyrinthe concernée (coordonnées de bloc)
 * @param wall     {@code true} pour fermer (la case devient un mur), {@code false} pour ouvrir
 * @param dueAtMs  instant d'application, en millisecondes de temps de jeu
 */
public record MazeChange(Position cell, boolean wall, long dueAtMs) {
	/** Vrai si le changement doit être appliqué à l'instant {@code nowMs}. */
	public boolean isDue(long nowMs) {
		return nowMs >= dueAtMs;
	}

	/** Le même changement, repoussé à {@code newDueAtMs}. */
	public MazeChange postponedTo(long newDueAtMs) {
		return new MazeChange(cell, wall, newDueAtMs);
	}
}
