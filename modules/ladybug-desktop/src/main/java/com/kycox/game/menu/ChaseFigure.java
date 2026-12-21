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

/**
 * Un personnage de la poursuite du menu, à l'instant demandé : qui il est, de quel côté il regarde et où le
 * poser dans la bande. Ne connaît ni image ni écran : chaque interface choisit ses images.
 *
 * @param role      ce que le personnage est
 * @param rank      sa place dans la file, de 0 (le premier fantôme) à 4 (Ladybug) ; sert à choisir la couleur
 * @param heading   le côté où il regarde
 * @param x         son abscisse, en pixels depuis le bord gauche de la bande (négative tant qu'il arrive)
 * @param y         son ordonnée, en pixels depuis le haut de la bande, ondulation comprise
 * @param mouthFrame l'image de la bouche de Ladybug, de 0 à {@link MenuChase#MOUTH_FRAMES} - 1 ; 0 pour un fantôme
 */
public record ChaseFigure(Role role, int rank, Heading heading, int x, int y, int mouthFrame) {

	/** Ce que le personnage est. */
	public enum Role {
		/** Un fantôme qui poursuit Ladybug. */
		GHOST,
		/** Un fantôme apeuré, qui fuit Ladybug. */
		SCARED_GHOST,
		/** Ladybug. */
		LADYBUG
	}

	/** Le côté où le personnage regarde. */
	public enum Heading {
		LEFT, RIGHT
	}
}
