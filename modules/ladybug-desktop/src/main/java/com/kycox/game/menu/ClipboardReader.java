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
package com.kycox.game.menu;

import java.util.Optional;

/** La lecture du presse-papiers, à part de l'écriture ({@link ClipboardPort}) : chacun ne demande que ce qu'il utilise. */
@FunctionalInterface
public interface ClipboardReader {
	/** @return le texte du presse-papiers ; vide s'il n'y en a pas ou s'il ne se lit pas */
	Optional<String> read();
}
