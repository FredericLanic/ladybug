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
import com.kycox.game.tools.Position;

/**
 * Ce que le clavier et les manettes savent demander au jeu : où en est-on, et les
 * ordres qui changent l'écran ou la partie. Les contrôleurs ne connaissent que cette
 * porte ; derrière elle se trouve le jeu du poste ({@link LocalControlTarget}) et,
 * plus tard, une partie distante.
 *
 * <p>Aucun type d'écran (Swing, libGDX) ici : l'interface est partagée par tous les bureaux.
 */
public interface ControlTarget {
	/** @return l'écran dont dépend le sens des touches */
	ControlPhase phase();

	/** Pose la question « quitter la partie ? ». */
	void askToQuitGame();

	/** Répond « oui » à la question : la partie s'arrête. */
	void quitGame();

	/** Répond « non » à la question : la partie continue. */
	void continueGame();

	/** Met la partie en pause, ou la reprend. */
	void togglePause();

	/** Met la partie en pause (sans basculer) : une manette a été perdue. */
	void pauseGame();

	/** Reprend la partie après une manette perdue : un appareil a pris le personnage. */
	void resumeGame();

	/** Quitte la salle : retour au menu. */
	void leaveRoom();

	/** Demande au personnage que pilote cet appareil de prendre cette direction ; sans effet si l'appareil n'en pilote aucun. */
	void move(InputSource device, Position direction);

	/** Passe les fantômes en camouflage, ou les en sort. */
	void toggleGhostCamouflage();

	/** Allume ou éteint la lampe. */
	void toggleLitLamp();
}
