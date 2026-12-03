package com.kycox.game.snapshot;

import com.kycox.game.tools.Position;

/**
 * Une porte à un battement donné (étape 7 bis.1).
 *
 * @param cell     case de la porte (coordonnées de bloc)
 * @param openness ouverture dessinée : 0 porte fermée, 1 porte ouverte, entre les deux
 *                 pendant qu'elle glisse (le passage est possible à partir de 0,5)
 * @param approached vrai si un personnage à pouvoir s'approche : la porte clignote
 */
public record DoorSnapshot(Position cell, double openness, boolean approached) {

	/** Une porte dont personne ne s'approche. */
	public DoorSnapshot(Position cell, double openness) {
		this(cell, openness, false);
	}
}
