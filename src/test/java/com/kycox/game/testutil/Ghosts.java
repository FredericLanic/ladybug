package com.kycox.game.testutil;

import com.kycox.game.body.ghost.Ghost;

/**
 * Fantômes de test. Depuis l'étape 6.5, Blinky, Pinky, Inky et Clyde ne sont
 * plus des classes : ce sont des {@link Ghost} qui ne diffèrent que par leur nom
 * (et ce que règle le XML).
 */
public final class Ghosts {

	private Ghosts() {
	}

	/** Un fantôme portant ce nom, sans autre réglage. */
	public static Ghost named(String name) {
		var ghost = new Ghost();
		ghost.setName(name);
		return ghost;
	}
}
