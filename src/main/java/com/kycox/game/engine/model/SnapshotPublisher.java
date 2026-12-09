package com.kycox.game.engine.model;

import com.kycox.game.snapshot.GameSnapshot;

/**
 * Annonce la photo de la partie à la fin de chaque battement (étape 8.5c-1).
 *
 * <p>Le modèle ne sait pas qui l'écoute : vues, sons, manette, et demain le réseau
 * ou une version Android. Sur le bureau, c'est un adaptateur Spring qui transforme
 * cet appel en événement ({@code engine.event.SpringSnapshotPublisher}) ; le cœur du
 * jeu, lui, ne dépend plus de Spring pour prévenir les autres.
 */
@FunctionalInterface
public interface SnapshotPublisher {

	/**
	 * Annonce la photo du battement qui se termine.
	 *
	 * @param model    le modèle qui a joué ce battement (les contrôleurs s'en servent)
	 * @param snapshot la photo de la partie à la fin du battement
	 */
	void publish(GameModelForController model, GameSnapshot snapshot);
}
