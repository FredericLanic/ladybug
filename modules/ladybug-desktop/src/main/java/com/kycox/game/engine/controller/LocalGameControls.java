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
 * Les ordres qui n'existent que pour le jeu du poste. En ligne, la partie est commune :
 * personne ne la met en pause, et le serveur règle le camouflage et la lampe.
 */
public interface LocalGameControls {
	/** Met la partie en pause, ou la reprend. */
	void togglePause();

	/** Met la partie en pause (sans basculer) : une manette a été perdue. */
	void pauseGame();

	/** Reprend la partie après une manette perdue : un appareil a pris le personnage. */
	void resumeGame();

	/** Passe les fantômes en camouflage, ou les en sort. */
	void toggleGhostCamouflage();

	/** Allume ou éteint la lampe. */
	void toggleLitLamp();
}
