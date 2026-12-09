package com.kycox.game.engine.view;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.kycox.game.engine.view.map.MazeTheme;

/**
 * Assemblage Spring de l'affichage (étape 8.5d-3) : le thème du labyrinthe.
 *
 * <p>Il vivait dans {@code application-context.xml}, qui devient commun au jeu sur ordinateur et
 * au futur serveur : or le thème utilise {@code java.awt.Color}, un serveur n'en a pas. Il se règle
 * maintenant dans {@code ladybug.properties} (clés {@code maze.theme.*}) ; sans clé, ce sont les
 * valeurs d'origine.
 *
 * <p>{@code @Primary} : un {@code application-context.xml} copié avant 8.5d-3 définit encore son
 * propre bean {@code MazeTheme} ; sans cela, deux thèmes feraient échouer le démarrage. Le thème des
 * propriétés l'emporte alors, et le réglage de l'ancien XML est ignoré.
 */
@Configuration
public class ViewConfiguration {

	/**
	 * @param wall          couleur des murs ({@code #RRGGBB})
	 * @param newLifeGold   or de la vie gagnée
	 * @param ghostReviver  point de régénération des fantômes
	 * @param teleportation point de téléportation
	 * @param strokeWidth   épaisseur du trait des murs, en pixels
	 * @param lampSoftness  part du rayon de la lampe qui s'estompe (0 à 1)
	 * @param tubeWalls     murs en tube ({@code true}) ou en trait plat
	 * @return le thème du labyrinthe ; une valeur illisible arrête le démarrage avec un message clair
	 */
	@Bean
	@Primary
	public MazeTheme mazeTheme(@Value("${maze.theme.wall:#2121FF}") String wall,
	        @Value("${maze.theme.new-life-gold:#FFC424}") String newLifeGold,
	        @Value("${maze.theme.ghost-reviver:#80FFFF}") String ghostReviver,
	        @Value("${maze.theme.teleportation:#FFFFFF}") String teleportation,
	        @Value("${maze.theme.stroke-width:2}") int strokeWidth,
	        @Value("${maze.theme.lamp-softness:0.4}") double lampSoftness,
	        @Value("${maze.theme.tube-walls:true}") boolean tubeWalls) {
		return MazeTheme.fromHex(wall, newLifeGold, ghostReviver, teleportation, strokeWidth, lampSoftness,
		        tubeWalls);
	}
}
