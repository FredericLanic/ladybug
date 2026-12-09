/**
 * La « photo » de la partie à un instant donné, que les vues et les sons lisent.
 *
 * <p>{@link com.kycox.game.snapshot.GameSnapshot} regroupe des objets en lecture
 * seule (des {@code record}) : {@code GhostSnapshot}, {@code LadybugSnapshot},
 * {@code MazeSnapshot}, {@code DoorSnapshot}, {@code LobbySnapshot}… Le modèle
 * ({@code engine.model.GameSnapshotFactory}) la fabrique à chaque battement ; la
 * vue n'a ainsi jamais besoin de toucher au modèle vivant (règle vérifiée par
 * {@code ArchitectureTest}). Ce découpage prépare aussi le réseau (étape 9) : une
 * photo se transporte, pas un objet vivant.</p>
 *
 * <p><b>Sens des dépendances</b> : ce paquet utilise {@code body} (pour les
 * couleurs et styles de fantômes), {@code constant} et {@code tools}. Il est
 * produit et lu par {@code engine}.</p>
 */
package com.kycox.game.snapshot;
