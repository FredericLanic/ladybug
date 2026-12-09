/**
 * Le démarrage du jeu : mode de lancement, emplacement des fichiers de
 * configuration, rapport et erreurs de démarrage.
 *
 * <p>{@link com.kycox.game.launcher.LaunchMode} dit comment le jeu se lance
 * (aujourd'hui {@code LOCAL} seulement ; les modes réseau viendront à l'étape 9).
 * {@link com.kycox.game.launcher.ConfigLocations} dit où chercher les fichiers de
 * configuration externes : un fichier posé dans le dossier courant (ou son
 * sous-dossier {@code config/}) l'emporte sur celui du jar.</p>
 *
 * <p><b>Sens des dépendances</b> : ce paquet n'importe aucun autre paquet du projet.</p>
 */
package com.kycox.game.launcher;
