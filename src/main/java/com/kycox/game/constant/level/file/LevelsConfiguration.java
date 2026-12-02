package com.kycox.game.constant.level.file;

import java.nio.file.Path;
import java.util.ArrayList;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.constant.level.generator.GeneratorSettings;
import com.kycox.game.constant.level.generator.LevelGenerator;
import com.kycox.game.engine.maze.ManageLevel;

/**
 * Fournit au jeu ses niveaux, lus dans les fichiers {@code levels/level-N.txt}
 * (étape 7B), à la place des anciens niveaux écrits en Java.
 *
 * <p>Le dossier {@code levels/} à côté du jar gagne sur celui du jar
 * ({@link LevelLoader}), comme pour les autres fichiers de réglage.
 *
 * <p>Après le dernier fichier, la partie continue avec des niveaux inventés par
 * {@link LevelGenerator} (étape 7F-3) : la graine est le numéro du niveau.
 */
@Configuration
public class LevelsConfiguration {
	@Bean
	public ManageLevel manageLevel() {
		var levels = new ArrayList<LevelStructure>();
		new LevelLoader(Path.of("")).loadAll().forEach(file -> levels.add(new FileLevel(file)));
		var settings = GeneratorSettings.defaults();
		return new ManageLevel(levels, number -> new FileLevel(LevelGenerator.generate(number, settings)));
	}
}
