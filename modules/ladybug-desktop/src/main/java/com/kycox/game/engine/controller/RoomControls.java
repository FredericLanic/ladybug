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
package com.kycox.game.engine.controller;

import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;

/**
 * Ce que le clavier et les manettes savent demander à la salle : entrer, choisir, lancer.
 * Derrière cette porte se trouve la salle du poste ({@link LocalRoom}) ou celle du serveur
 * ({@link OnlineRoom}).
 *
 * <p>Aucun type d'écran (Swing, libGDX) ici : l'interface est partagée par tous les bureaux.
 */
public interface RoomControls {
	/** Une commande d'un appareil : choisir un personnage, régler la partie, la lancer ou sortir. */
	void apply(InputSource device, MenuCommand command);

	/** L'appareil entre dans la salle et reçoit un personnage libre ; sans effet s'il y est déjà. */
	void join(InputSource device);

	/** L'appareil quitte la salle. */
	void leave(InputSource device);

	/** @return vrai si l'appareil a sa place dans la salle */
	boolean contains(InputSource device);

	/** La touche Entrée : l'organisateur lance la partie. */
	void launchFromKeyboard();

	/** La touche « + » : un joueur de plus. */
	void addKeyboardPlayer();

	/** La touche « − » : un joueur de moins. */
	void removeLastPlayer();
}
