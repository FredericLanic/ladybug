package com.kycox.game.constant.level.file;

import java.nio.file.Path;
import java.util.ArrayList;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.engine.maze.ManageLevel;

/**
 * Fournit au jeu ses niveaux, lus dans les fichiers {@code levels/level-N.txt}
 * (étape 7B), à la place des anciennes classes {@code SecondGenerationLevelN}.
 *
 * <p>Le dossier {@code levels/} à côté du jar gagne sur celui du jar
 * ({@link LevelLoader}), comme pour les autres fichiers de réglage.
 */
@Configuration
public class LevelsConfiguration {
	@Bean
	public ManageLevel manageLevel() {
		var levels = new ArrayList<LevelStructure>();
		new LevelLoader(Path.of("")).loadAll().forEach(file -> levels.add(new FileLevel(file)));
		return new ManageLevel(levels);
	}
}
