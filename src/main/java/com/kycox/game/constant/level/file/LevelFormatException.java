package com.kycox.game.constant.level.file;

/**
 * Le fichier de niveau est mal écrit (étape 7.2). Le message est en français et
 * donne le nom du niveau et, quand on la connaît, la ligne fautive, pour que
 * l'auteur du fichier retrouve l'erreur sans chercher.
 */
public class LevelFormatException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	/** Erreur sur une ligne précise (numérotée à partir de 1). */
	public LevelFormatException(String levelName, int lineNumber, String message) {
		super("Niveau " + levelName + ", ligne " + lineNumber + " : " + message);
	}

	/** Erreur qui concerne le fichier entier (clé obligatoire absente, par exemple). */
	public LevelFormatException(String levelName, String message) {
		super("Niveau " + levelName + " : " + message);
	}
}
