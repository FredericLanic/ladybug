package com.kycox.game.protocol;

/**
 * Les réglages d'une partie, choisis dans « Paramètres ».
 *
 * @param litLamp    mode lampe : chacun ne voit qu'autour de son personnage
 * @param startLevel le niveau de départ, 1 au moins (le serveur refuse au-delà du dernier)
 */
public record GameSettings(boolean litLamp, int startLevel) {
	public GameSettings {
		if (startLevel < 1) {
			throw new IllegalArgumentException("startLevel : 1 au moins, reçu " + startLevel);
		}
	}
}
