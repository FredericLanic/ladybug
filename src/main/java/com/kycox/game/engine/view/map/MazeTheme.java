package com.kycox.game.engine.view.map;

import java.awt.Color;

/**
 * Le thème du labyrinthe : les couleurs de ses murs et de ses points marquants,
 * et l'épaisseur du trait. Étape 7E : ces valeurs étaient écrites en dur dans
 * {@code MazeColors}, {@code ScreenBlockView} et {@code LinesRendering} ; elles
 * sont maintenant réunies ici et réglables dans {@code application-context.xml}
 * (bean {@code MazeTheme}), sans recompiler. C'est la base des skins.
 *
 * <p>Les gommes et les méga-gommes sont des images ({@code LevelImages}), elles ne
 * font donc pas partie de ce thème.</p>
 *
 * @param wall           couleur des murs
 * @param newLifeGold    teinte des murs et du texte « +1 VIE » quand une vie est gagnée (D25)
 * @param ghostReviver   couleur du point de régénération des fantômes
 * @param teleportation  couleur du point des téléporteurs
 * @param strokeWidth    épaisseur du trait des murs en traits fins, en pixels
 */
public record MazeTheme(Color wall, Color newLifeGold, Color ghostReviver, Color teleportation, int strokeWidth) {

	public MazeTheme {
		if (strokeWidth <= 0) {
			throw new IllegalArgumentException("L'épaisseur du trait doit être positive : " + strokeWidth);
		}
	}

	/**
	 * Le thème d'origine de Ladybug : murs bleus, or de la vie gagnée, point de
	 * régénération cyan, point de téléportation blanc, trait de 2 pixels.
	 */
	public static MazeTheme defaults() {
		return new MazeTheme(new Color(33, 33, 255), new Color(255, 196, 36), new Color(128, 255, 255),
		        new Color(255, 255, 255), 2);
	}

	/**
	 * Construit un thème à partir de couleurs écrites en hexadécimal ({@code #2121FF}),
	 * telles qu'on les lit dans le XML. Une couleur illisible arrête le démarrage
	 * avec un message clair.
	 */
	public static MazeTheme fromHex(String wall, String newLifeGold, String ghostReviver, String teleportation,
	        int strokeWidth) {
		return new MazeTheme(color("wall", wall), color("newLifeGold", newLifeGold),
		        color("ghostReviver", ghostReviver), color("teleportation", teleportation), strokeWidth);
	}

	private static Color color(String name, String hex) {
		try {
			return Color.decode(hex);
		} catch (NumberFormatException | NullPointerException e) {
			throw new IllegalArgumentException("Couleur illisible pour « " + name + " » : " + hex
			        + " (attendu : #RRGGBB)", e);
		}
	}
}
