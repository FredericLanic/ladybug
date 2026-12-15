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
package com.kycox.game.input;

import com.kycox.game.tools.Position;

/**
 * Le « contrôleur » de l'ordinateur : comme le clavier ou la manette, il donne un
 * ordre de direction à un personnage, mais c'est le pilote ({@code LadybugPilot})
 * qui le choisit. Il vit ici, avec les autres entrées, parce que seules les
 * entrées écrivent dans une {@link PlayerInput} (règle d'architecture).
 */
public final class ComputerDriver {
	private ComputerDriver() {
	}

	/**
	 * Demande cette direction au nom de l'ordinateur.
	 *
	 * @param input     la boîte aux lettres du personnage piloté
	 * @param direction la direction choisie par le pilote
	 */
	public static void drive(PlayerInput input, Position direction) {
		input.request(direction, InputSource.COMPUTER);
	}
}
