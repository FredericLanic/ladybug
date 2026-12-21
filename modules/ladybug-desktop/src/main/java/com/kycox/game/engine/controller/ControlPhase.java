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

/**
 * Où en est le jeu, du point de vue de ceux qui donnent des ordres (clavier, manettes) :
 * ce que signifie une touche dépend de l'écran montré.
 */
public enum ControlPhase {
	/** Le menu d'accueil. */
	MENU,
	/** La salle, avant une partie à plusieurs. */
	ROOM,
	/** La partie se joue. */
	GAME,
	/** La question « quitter la partie ? » est posée. */
	QUIT_QUESTION,
	/** Tout le reste (démarrage, fin de niveau…) : seules les commandes communes répondent. */
	OTHER
}
