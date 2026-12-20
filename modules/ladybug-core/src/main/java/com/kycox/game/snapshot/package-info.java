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
 * La « photo » de la partie à un instant donné, que les vues et les sons lisent.
 *
 * <p>{@link com.kycox.game.snapshot.GameSnapshot} regroupe des objets en lecture
 * seule (des {@code record}) : {@code GhostSnapshot}, {@code LadybugSnapshot},
 * {@code MazeSnapshot}, {@code DoorSnapshot}… Le modèle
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
