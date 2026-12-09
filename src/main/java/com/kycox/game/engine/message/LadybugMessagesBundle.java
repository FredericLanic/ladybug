package com.kycox.game.engine.message;

/**
 * Les textes affichés par le jeu, dans la langue du poste (étape 8.5c-2).
 *
 * <p>Le cœur ne sait pas d'où viennent les textes : sur le bureau, c'est
 * {@code spring.SpringMessagesBundle} qui les lit dans les fichiers de messages ;
 * demain, une version Android pourra fournir les siens.
 */
@FunctionalInterface
public interface LadybugMessagesBundle {

	/**
	 * Le texte associé à une clé.
	 *
	 * @param key la clé du message (par exemple {@code welcome})
	 * @return le texte dans la langue du poste, ou la clé elle-même si elle est inconnue
	 */
	String getMessage(String key);
}
