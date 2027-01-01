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
 * La logique d'affichage commune à toutes les interfaces, sans dessin : contour des murs
 * ({@code MazeOutline}), traits à tracer ({@code WallStrokes}), rayons et caméra de la vue à la
 * première personne ({@code RayCaster}, {@code FpsCamera}), règles d'écoute ({@code SoundRules}), et ce qu'on peut montrer des zones
 * cachées ({@code HiddenZoneView}).
 *
 * <p>Ne connaît que le cœur du jeu : ni Spring, ni bibliothèque de dessin.</p>
 */
package com.kycox.game.presentation;
