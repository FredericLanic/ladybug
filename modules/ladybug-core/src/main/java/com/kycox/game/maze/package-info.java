/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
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
 *   <li>{@code path} : les distances de chaque case à une case de départ ({@code DistanceMap}) ;</li>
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
