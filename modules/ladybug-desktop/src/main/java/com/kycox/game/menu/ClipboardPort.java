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

/** Le presse-papiers de l'interface : ce que le socle lui demande, sans savoir quelle technique l'écrit. */
@FunctionalInterface
public interface ClipboardPort {
	/**
	 * Met ce texte dans le presse-papiers.
	 *
	 * @return vrai si c'est fait ; faux si le presse-papiers est indisponible
	 */
	boolean copy(String text);
}
