package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * L'assemblage Spring des niveaux : le dépôt du dernier niveau reçoit le dossier de
 * sauvegarde que la configuration lui donne.
 */
class LevelsConfigurationSpringTest {
	@TempDir
	Path directory;

	@Test
	@DisplayName("le dépôt du dernier niveau écrit dans le dossier donné par la configuration")
	void theRepositoryUsesTheConfiguredDirectory() {
		var repository = new LevelsConfiguration().levelRepository(directory.toString());

		repository.saveNumLevel(5);

		assertThat(directory.resolve("numLevel.txt")).exists();
		assertThat(repository.getNumLevel()).isEqualTo(5);
	}
}
