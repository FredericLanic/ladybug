package com.kycox.game.engine.sound;

import com.kycox.game.constant.sounds.Sounds;

/**
 * Durée des sons, dont le modèle a besoin pour régler ses attentes (étape 8.5b-3b).
 *
 * <p>Certaines attentes du jeu durent exactement le temps d'un son : la musique
 * du début de niveau, l'intermède entre deux niveaux, l'agonie de Ladybug. Le
 * cœur demande ces durées sans savoir d'où elles viennent : sur le poste de
 * travail, {@code WavSoundDurations} les lit dans les fichiers {@code .wav} ;
 * une autre plateforme (Android, serveur) fournira sa propre implémentation.
 */
public interface SoundDurations {

	/**
	 * Durée du son en millisecondes ; 0 si elle est inconnue.
	 *
	 * @param sound le son dont on veut la durée
	 * @return la durée en millisecondes
	 */
	long of(Sounds sound);
}
