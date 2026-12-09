package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LevelLoaderTest {
	@TempDir
	Path workingDirectory;

	private void writeExternal(String fileName, String text) throws IOException {
		var dir = workingDirectory.resolve("levels");
		Files.createDirectories(dir);
		Files.writeString(dir.resolve(fileName), text);
	}

	@Test
	@DisplayName("sans fichier externe, le niveau vient du classpath")
	void loadsFromClasspath() {
		var level = new LevelLoader(workingDirectory).load("sample");
		assertThat(level.name()).isEqualTo("Exemple du classpath");
		assertThat(level.width()).isEqualTo(4);
	}

	@Test
	@DisplayName("un fichier du dossier courant gagne sur celui du classpath")
	void externalFileWins() throws IOException {
		writeExternal("sample.txt", "name: Externe\nstart: 1,1\nregen: 2,1\n---\n#####\n#...#\n#####\n");
		var level = new LevelLoader(workingDirectory).load("sample");
		assertThat(level.name()).isEqualTo("Externe");
		assertThat(level.width()).isEqualTo(5);
	}

	@Test
	@DisplayName("un niveau absent des deux endroits est signalé, avec les endroits cherchés")
	void missingLevel() {
		assertThatThrownBy(() -> new LevelLoader(workingDirectory).load("nexistepas"))
		        .isInstanceOf(LevelFormatException.class).hasMessageContaining("nexistepas")
		        .hasMessageContaining("introuvable").hasMessageContaining("classpath");
	}

	@Test
	@DisplayName("un fichier mal écrit lève l'erreur de l'analyseur, avec la ligne")
	void malformedFile() throws IOException {
		writeExternal("bad.txt", "start: 1,1\nregen: 2,1\ncouleur: bleu\n---\n####\n#..#\n####\n");
		assertThatThrownBy(() -> new LevelLoader(workingDirectory).load("bad"))
		        .isInstanceOf(LevelFormatException.class).hasMessageContaining("ligne 3");
	}

	@Test
	@DisplayName("un niveau bien écrit mais injouable est refusé, avec toutes les erreurs")
	void unplayableFile() throws IOException {
		writeExternal("wall.txt", "start: 0,0\nregen: 0,1\n---\n####\n#..#\n####\n");
		assertThatThrownBy(() -> new LevelLoader(workingDirectory).load("wall"))
		        .isInstanceOf(LevelFormatException.class).hasMessageContaining("pas jouable")
		        .hasMessageContaining("départ de Ladybug").hasMessageContaining("régénération");
	}

	private static final String SIMPLE = "start: 1,1\nregen: 2,1\n---\n####\n#..#\n####\n";

	@Test
	@DisplayName("exists voit un fichier du dossier courant et un fichier du classpath, pas un absent")
	void existsLooksInBothPlaces() throws IOException {
		writeExternal("only-here.txt", SIMPLE);
		var loader = new LevelLoader(workingDirectory);
		assertThat(loader.exists("only-here")).isTrue();
		assertThat(loader.exists("sample")).isTrue();
		assertThat(loader.exists("absent")).isFalse();
	}

	@Test
	@DisplayName("loadAll charge level-1, level-2, ... dans l'ordre jusqu'au premier numéro absent ; un fichier externe remplace ou ajoute")
	void loadAllStopsAtFirstGap() throws IOException {
		// le classpath de test contient les 8 niveaux du jeu
		writeExternal("level-1.txt", "name: Un remplacé\n" + SIMPLE);
		writeExternal("level-9.txt", "name: Neuf ajouté\n" + SIMPLE);
		writeExternal("level-11.txt", "name: Onze ignoré\n" + SIMPLE);
		var names = new LevelLoader(workingDirectory).loadAll().stream().map(LevelFile::name).toList();
		assertThat(names).hasSize(9);
		assertThat(names.get(0)).isEqualTo("Un remplacé");
		assertThat(names.get(1)).isEqualTo("Niveau 2");
		assertThat(names.get(8)).isEqualTo("Neuf ajouté");
		assertThat(names).doesNotContain("Onze ignoré");
	}

	@Test
	@DisplayName("un niveau injouable dans la série est signalé, pas ignoré")
	void loadAllReportsBadLevel() throws IOException {
		writeExternal("level-1.txt", "start: 0,0\nregen: 0,1\n---\n####\n#..#\n####\n");
		assertThatThrownBy(() -> new LevelLoader(workingDirectory).loadAll()).isInstanceOf(LevelFormatException.class)
		        .hasMessageContaining("pas jouable");
	}
}
