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

/**
 * Une place à l'écran, en pixels, l'origine en bas à gauche comme OpenGL.
 *
 * @param worldHeight la hauteur qu'on y voit, en pixels du jeu : le jeu, puis la place des commandes
 */
public record ScreenArea(int x, int y, int width, int height, float worldHeight) {
}
