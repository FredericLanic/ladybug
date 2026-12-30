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
 * L'assemblage d'une partie sans Spring (plan 15f, A2), pour Android et libGDX.
 *
 * <p>C'est le bord du cœur : ce paquet connaît les classes du jeu, aucune d'elles
 * ne le connaît. Les réglages des personnages existent aussi dans
 * {@code application-context.xml} (PC et serveur) ; un test de
 * {@code ladybug-spring} échoue si les deux divergent.</p>
 */
package com.kycox.game.assembly;
