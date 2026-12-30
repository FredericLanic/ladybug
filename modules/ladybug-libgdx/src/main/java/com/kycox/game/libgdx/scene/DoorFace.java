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
package com.kycox.game.libgdx.scene;

import java.util.List;
import java.util.Optional;

/**
 * Une face de porte, en pointillés.
 *
 * @param erase  le trait du mur à effacer d'abord, vide pour le garder dessous
 * @param dashes les pointillés
 * @param alpha  de 0 à 1
 */
public record DoorFace(Optional<Segment> erase, List<Segment> dashes, float alpha) {
}
