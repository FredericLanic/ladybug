package com.kycox.game.protocol;

/** Les constantes du protocole entre le serveur web et le navigateur. */
public final class Protocol {

	/**
	 * Version annoncée à la connexion ; elle augmente dès que la forme d'un message
	 * change, pour qu'un navigateur resté sur l'ancienne page soit refusé.
	 */
	public static final int VERSION = 1;

	private Protocol() {
	}
}
