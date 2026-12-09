package com.kycox.game.spring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

import com.kycox.game.properties.GameProperties;

/**
 * Assemblage Spring des réglages du jeu (étape 8.5c-3) : lit {@code ladybug.properties} et
 * en fait le {@link GameProperties} que les vues et les contrôleurs se partagent.
 */
@Configuration
@PropertySource("classpath:ladybug.properties")
public class GamePropertiesConfiguration {

	/**
	 * @param ghostHat       {@code ghosts.hat}
	 * @param ghostsHeadband {@code ghosts.headband}
	 * @param ladybugColor   {@code ladybug.color}
	 * @param ladybugSkin    {@code ladybug.skin}
	 * @param spritesVolume  {@code sprites.volume} (« 1 » si le fichier ne le dit pas)
	 * @return les réglages du jeu, affichés dans le journal au démarrage
	 */
	@Bean(initMethod = "init")
	public GameProperties gameProperties(@Value("${ghosts.hat}") String ghostHat,
	        @Value("${ghosts.headband}") String ghostsHeadband, @Value("${ladybug.color}") String ladybugColor,
	        @Value("${ladybug.skin}") String ladybugSkin, @Value("${sprites.volume:1}") String spritesVolume) {
		return new GameProperties(ghostHat, ghostsHeadband, ladybugColor, ladybugSkin, spritesVolume);
	}
}
