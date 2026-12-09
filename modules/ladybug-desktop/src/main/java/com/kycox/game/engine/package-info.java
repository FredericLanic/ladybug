/**
 * Le moteur du jeu : il relie le modèle, les vues, les sons et les contrôleurs.
 *
 * <ul>
 *   <li>{@code model} : les règles et l'état de la partie ({@code GameModel},
 *       {@code Lobby}, {@code Doors}, {@code GameSnapshotFactory}) ;</li>
 *   <li>{@code controller} : clavier et manette Xbox, qui écrivent les ordres des
 *       joueurs ;</li>
 *   <li>{@code view} : l'affichage Swing ({@code CentralView}, {@code MainFrame}) ;</li>
 *   <li>{@code sound}, {@code message}, {@code score} : sons, textes et score ;</li>
 *   <li>{@code loop} : la boucle du jeu (le « battement »).</li>
 * </ul>
 *
 * <p>Ce qui relie le modèle aux vues, aux sons et à la manette : à chaque battement,
 * le modèle annonce sa photo à un {@code model.SnapshotPublisher} (étape 8.5c-1),
 * que l'adaptateur {@code spring.SpringSnapshotPublisher} transforme en événement
 * Spring ({@code event.EventGameModel}) qui transporte la
 * photo de la partie ({@code GameSnapshot}) ; ceux qui l'écoutent la lisent
 * (motif Observer). {@link com.kycox.game.engine.Engine} est une toute petite
 * classe de réglage (la durée de la couleur du labyrinthe après une vie gagnée).</p>
 *
 * <p><b>Sens des dépendances</b> : c'est le sommet de l'arbre. Il utilise tous les
 * autres paquets ; aucun d'eux ne l'importe (règle ArchUnit : pas de boucle).</p>
 */
package com.kycox.game.engine;
