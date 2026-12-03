package com.kycox.game.engine.view.map;

import java.awt.Color;
import java.util.List;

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
 * @param lampSoftness   part du rayon de la lampe qui s'estompe en dégradé, de 0 (bord net) à 1 (dégradé sur tout le rayon)
 * @param tubeWalls      vrai pour dessiner les murs en traits fins comme des tubes (bord sombre, cœur, liseré
 *                       clair en haut à gauche) ; faux pour le trait plat d'origine
 */
public record MazeTheme(Color wall, Color newLifeGold, Color ghostReviver, Color teleportation, int strokeWidth,
        double lampSoftness, boolean tubeWalls) {

	/**
	 * Une couche du tube, dessinée dans l'ordre : le bord sombre d'abord, le liseré
	 * clair en dernier.
	 *
	 * @param color  couleur du trait
	 * @param width  épaisseur du trait, en pixels
	 * @param offset décalage du trait vers le haut et la gauche, en pixels
	 */
	public record TubeLayer(Color color, int width, int offset) {
	}

	/** Thème au trait plat : le constructeur d'avant l'option {@code tubeWalls}. */
	public MazeTheme(Color wall, Color newLifeGold, Color ghostReviver, Color teleportation, int strokeWidth,
	        double lampSoftness) {
		this(wall, newLifeGold, ghostReviver, teleportation, strokeWidth, lampSoftness, false);
	}

	public MazeTheme {
		if (strokeWidth <= 0) {
			throw new IllegalArgumentException("L'épaisseur du trait doit être positive : " + strokeWidth);
		}
		if (lampSoftness < 0 || lampSoftness > 1) {
			throw new IllegalArgumentException("L'adoucissement de la lampe doit être entre 0 et 1 : " + lampSoftness);
		}
	}

	/**
	 * Le thème d'origine de Ladybug : murs bleus, or de la vie gagnée, point de
	 * régénération cyan, point de téléportation blanc, trait de 2 pixels.
	 */
	public static MazeTheme defaults() {
		return new MazeTheme(new Color(33, 33, 255), new Color(255, 196, 36), new Color(128, 255, 255),
		        new Color(255, 255, 255), 2, 0.4, false);
	}

	/** Le même thème, avec les murs en tube ou en trait plat. */
	public MazeTheme withTubeWalls(boolean tube) {
		return new MazeTheme(wall, newLifeGold, ghostReviver, teleportation, strokeWidth, lampSoftness, tube);
	}

	/**
	 * Les couches du tube, tirées de la couleur des murs et de l'épaisseur du trait :
	 * un bord sombre (4 × l'épaisseur), le cœur à la couleur des murs (3 ×), une
	 * bande plus claire (1,5 ×), puis un liseré presque blanc d'un pixel, décalé vers
	 * le haut et la gauche : la lumière vient de là.
	 */
	public List<TubeLayer> tubeLayers() {
		return List.of(new TubeLayer(mix(wall, Color.BLACK, 0.7), 4 * strokeWidth, 0),
		        new TubeLayer(wall, 3 * strokeWidth, 0),
		        new TubeLayer(mix(wall, Color.WHITE, 0.3), Math.max(1, Math.round(1.5f * strokeWidth)), 0),
		        new TubeLayer(mix(wall, Color.WHITE, 0.8), 1, 1));
	}

	/** Couleur d'une porte (7 bis.1) : celle des murs, tirée vers l'ambre, pour qu'elle s'en distingue sans jurer. */
	public Color door() {
		return mix(wall, new Color(255, 170, 40), 0.7);
	}

	/** Couleur des lignes d'une porte en rendu en traits : celle des murs, tirée vers le violet pour rester dans la gamme. */
	public Color doorLine() {
		return mix(wall, new Color(200, 50, 255), 0.5);
	}

	/** Mélange de {@code color} avec {@code other} : {@code part} = 0 donne {@code color}, 1 donne {@code other}. */
	private static Color mix(Color color, Color other, double part) {
		return new Color((int) Math.round(color.getRed() + (other.getRed() - color.getRed()) * part),
		        (int) Math.round(color.getGreen() + (other.getGreen() - color.getGreen()) * part),
		        (int) Math.round(color.getBlue() + (other.getBlue() - color.getBlue()) * part));
	}

	/**
	 * Construit un thème à partir de couleurs écrites en hexadécimal ({@code #2121FF}),
	 * telles qu'on les lit dans le XML. Une couleur illisible arrête le démarrage
	 * avec un message clair.
	 */
	public static MazeTheme fromHex(String wall, String newLifeGold, String ghostReviver, String teleportation,
	        int strokeWidth, double lampSoftness) {
		return fromHex(wall, newLifeGold, ghostReviver, teleportation, strokeWidth, lampSoftness, false);
	}

	/** Comme ci-dessus, avec le choix des murs en tube ({@code true}) ou en trait plat ({@code false}). */
	public static MazeTheme fromHex(String wall, String newLifeGold, String ghostReviver, String teleportation,
	        int strokeWidth, double lampSoftness, boolean tubeWalls) {
		return new MazeTheme(color("wall", wall), color("newLifeGold", newLifeGold),
		        color("ghostReviver", ghostReviver), color("teleportation", teleportation), strokeWidth, lampSoftness,
		        tubeWalls);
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
