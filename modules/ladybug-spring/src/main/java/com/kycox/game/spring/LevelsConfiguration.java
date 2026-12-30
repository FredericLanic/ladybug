package com.kycox.game.spring;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.assembly.LevelCatalog;
import com.kycox.game.maze.ManageLevel;
import com.kycox.game.maze.repo.LevelRepository;

/**
 * Assemblage Spring des niveaux (étape 8.5c-3) : fournit au jeu les niveaux de
 * {@link LevelCatalog}, les mêmes que l'assemblage sans Spring.
 *
 * <p>Fournit aussi le {@link LevelRepository} : son dossier de sauvegarde vient de
 * la propriété {@code ladybug.save.dir}, lue ici pour que le cœur ne dépende pas de
 * Spring.</p>
 */
@Configuration
public class LevelsConfiguration {
	@Bean
	public ManageLevel manageLevel() {
		return LevelCatalog.load(Path.of(""));
	}

	/**
	 * La sauvegarde du dernier niveau atteint.
	 *
	 * @param saveDirectory le dossier de sauvegarde ({@code ladybug.save.dir}), vide pour le dossier temporaire
	 * @return le dépôt du dernier niveau
	 */
	@Bean
	public LevelRepository levelRepository(@Value("${ladybug.save.dir:}") String saveDirectory) {
		return new LevelRepository(saveDirectory);
	}
}
