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
package com.kycox.game.presentation.intro;

import com.kycox.game.tools.Position;

/**
 * Ladybug à un instant de l'intro, en unités du logo.
 *
 * @param x          abscisse de son centre
 * @param y          ordonnée de son centre
 * @param radius     son rayon
 * @param heading    la direction où elle regarde
 * @param mouthFrame l'image de la bouche, de 0 (fermée) à 3
 * @param flattening de 0 (ronde) à 1 (le plus aplatie), quand elle retombe sur une lettre
 */
public record LadybugPose(double x, double y, double radius, Position heading, int mouthFrame, double flattening) {
}
