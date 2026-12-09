package com.kycox.game.maze.repo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * La sauvegarde du dernier niveau atteint : écrite dans {@code numLevel.txt}, relue
 * au démarrage suivant, et sans erreur quand le fichier manque ou est illisible.
 */
class LevelRepositoryTest {
	@TempDir
	Path directory;

	@Test
	@DisplayName("un niveau sauvegardé est relu à l'identique")
	void aSavedLevelIsReadBack() {
		var repository = new LevelRepository(directory.toString());

		repository.saveNumLevel(7);

		assertThat(repository.getNumLevel()).isEqualTo(7);
	}

	@Test
	@DisplayName("sans sauvegarde, on repart du niveau 0")
	void noSaveMeansLevelZero() {
		assertThat(new LevelRepository(directory.resolve("absent").toString()).getNumLevel()).isZero();
	}

	@Test
	@DisplayName("le dossier de sauvegarde est créé s'il n'existe pas")
	void theSaveDirectoryIsCreated() {
		var inner = directory.resolve("a").resolve("b");

		new LevelRepository(inner.toString()).saveNumLevel(3);

		assertThat(inner.resolve("numLevel.txt")).exists();
	}

	@Test
	@DisplayName("un fichier qui ne contient pas un nombre donne le niveau 0")
	void aNonNumericFileMeansLevelZero() throws IOException {
		Files.writeString(directory.resolve("numLevel.txt"), "pas un nombre");

		assertThat(new LevelRepository(directory.toString()).getNumLevel()).isZero();
	}

	@Test
	@DisplayName("un fichier vide donne le niveau 0")
	void anEmptyFileMeansLevelZero() throws IOException {
		Files.writeString(directory.resolve("numLevel.txt"), "");

		assertThat(new LevelRepository(directory.toString()).getNumLevel()).isZero();
	}

	@Test
	@DisplayName("sans dossier choisi, la sauvegarde va dans le dossier temporaire (labybug)")
	void aBlankDirectoryUsesTheTemporaryFolder() {
		var repository = new LevelRepository("");

		repository.saveNumLevel(1);

		assertThat(Path.of(System.getProperty("java.io.tmpdir")).resolve("labybug").resolve("numLevel.txt")).exists();
		assertThat(repository.getNumLevel()).isEqualTo(1);
	}

	@Test
	@DisplayName("si le dossier de sauvegarde est en réalité un fichier, l'écriture échoue clairement")
	void savingIntoAFileFails() throws IOException {
		var file = Files.writeString(directory.resolve("fichier"), "x");

		assertThatThrownBy(() -> new LevelRepository(file.toString()).saveNumLevel(2))
		        .isInstanceOf(RuntimeException.class).hasCauseInstanceOf(IOException.class);
	}
}
