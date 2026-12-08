/**
 * Le labyrinthe : la grille de cases, ses murs, ses portes et ses niveaux.
 *
 * <ul>
 *   <li>{@link com.kycox.game.maze.Maze} et {@link com.kycox.game.maze.ScreenBlock} :
 *       la grille et chacune de ses cases (gomme, fruit, bordures) ;</li>
 *   <li>{@link com.kycox.game.maze.ManageLevel}, {@code FileLevel},
 *       {@code LevelStructure} : le passage d'un niveau à l'autre ;</li>
 *   <li>{@code MazeChange}, {@code MazeChangeScheduler}, {@code DoorController} :
 *       les murs qui changent pendant la partie (portes, chemins cachés) ;</li>
 *   <li>{@code path} : le calcul du plus court chemin ({@code Dijkstra}) ;</li>
 *   <li>{@code repo} : la sauvegarde du dernier niveau atteint ({@code LevelRepository}).</li>
 * </ul>
 *
 * <p><b>Sens des dépendances</b> : ce paquet utilise {@code constant} (données des
 * niveaux) et {@code tools}, jamais {@code body} ni {@code engine}. Il est
 * devenu un paquet de premier niveau à l'étape 8 (il s'appelait
 * {@code engine.maze}), pour que les personnages puissent l'utiliser sans
 * dépendre de {@code engine}.</p>
 */
package com.kycox.game.maze;
