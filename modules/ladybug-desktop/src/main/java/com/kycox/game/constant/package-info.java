/**
 * Tout ce qui est « donné » plutôt que « calculé » : images, sons, polices,
 * statuts, et les données des niveaux.
 *
 * <ul>
 *   <li>{@code ghost}, {@code ladybug}, {@code fruits}, {@code game} : images et
 *       statuts des personnages et du jeu ;</li>
 *   <li>{@code level} : les trois rendus du labyrinthe (images 492, 584, lignes) ;</li>
 *   <li>{@code level.file} : le format des fichiers de niveau ({@code LevelFile},
 *       {@code LevelLoader}, {@code LevelParser}, {@code LevelValidator}) ;</li>
 *   <li>{@code level.generator} : les niveaux inventés ({@code LevelGenerator},
 *       {@code GeneratorSettings}) ;</li>
 *   <li>{@code contract}, {@code font}, {@code sounds}, {@code xbox} : le reste.</li>
 * </ul>
 *
 * <p><b>Sens des dépendances</b> : ce paquet n'utilise que {@code tools} (et
 * {@code properties} pour une valeur de réglage). Les contrats et les classes
 * qui dépendaient du labyrinthe ou des personnages en sont sortis à l'étape 8
 * (dette D29), pour que {@code constant} reste en bas de l'arbre.</p>
 */
package com.kycox.game.constant;
