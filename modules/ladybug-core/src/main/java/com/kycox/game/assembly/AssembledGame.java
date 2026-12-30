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
package com.kycox.game.assembly;

import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.PlayerInputs;

/**
 * Une partie prête à tourner.
 *
 * @param model  le modèle du jeu, à faire avancer par une {@code GameLoop}
 * @param inputs les ordres de déplacement des joueurs
 */
public record AssembledGame(GameModel model, PlayerInputs inputs) {
}
