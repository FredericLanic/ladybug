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
package com.kycox.game.snapshot;

import com.kycox.game.tools.Position;

/**
 * Le personnage que suit la caméra d'un poste (vue à la première personne) : un Ladybug
 * ou un fantôme, vu par sa position et sa direction.
 *
 * @param name      nom du personnage
 * @param position  coin haut-gauche de sa case, en pixels
 * @param direction direction où il regarde (nulle à l'arrêt)
 * @param ghost     vrai pour un fantôme
 */
public record FollowedCharacter(String name, Position position, Position direction, boolean ghost) {
}
