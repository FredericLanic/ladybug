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
package com.kycox.game.snapshot;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.tools.Position;

/**
 * Ladybug à un battement donné (étape 4.6).
 *
 * @param name            nom affiché
 * @param color           sa couleur
 * @param position        position en pixels
 * @param block           case occupée
 * @param viewDirection   direction du regard (pour l'image)
 * @param status          statut (normal, mourante, morte…)
 * @param leftLifes       vies restantes
 * @param newLife         vrai au battement où une vie est gagnée
 * @param speedIndex      indice de vitesse
 * @param eatenAMegaPoint vrai au battement où une méga-gomme est mangée
 * @param toBeTeleported  vrai juste avant une téléportation
 * @param agonyDuration   durée de l'animation de mort, en millisecondes
 * @param protectedFromGhosts vrai juste après un retour en jeu, à plusieurs
 * @param countsLives     vrai quand ses vies comptent : la vue ne les montre qu'alors
 */
public record LadybugSnapshot(String name, LadybugColor color, Position position, Position block,
        Position viewDirection, LadybugStatus status, int leftLifes, boolean newLife, int speedIndex,
        boolean eatenAMegaPoint, boolean toBeTeleported, long agonyDuration, boolean protectedFromGhosts,
        boolean countsLives) {

	/** La photo d'un Ladybug dont les vies comptent. */
	public LadybugSnapshot(String name, LadybugColor color, Position position, Position block, Position viewDirection,
	        LadybugStatus status, int leftLifes, boolean newLife, int speedIndex, boolean eatenAMegaPoint,
	        boolean toBeTeleported, long agonyDuration, boolean protectedFromGhosts) {
		this(name, color, position, block, viewDirection, status, leftLifes, newLife, speedIndex, eatenAMegaPoint,
		        toBeTeleported, agonyDuration, protectedFromGhosts, true);
	}

	/** La photo d'un Ladybug bleu et non protégé : ce qu'il est quand on ne précise rien. */
	public LadybugSnapshot(String name, Position position, Position block, Position viewDirection,
	        LadybugStatus status, int leftLifes, boolean newLife, int speedIndex, boolean eatenAMegaPoint,
	        boolean toBeTeleported, long agonyDuration) {
		this(name, LadybugColor.BLUE, position, block, viewDirection, status, leftLifes, newLife, speedIndex,
		        eatenAMegaPoint, toBeTeleported, agonyDuration, false);
	}
}
