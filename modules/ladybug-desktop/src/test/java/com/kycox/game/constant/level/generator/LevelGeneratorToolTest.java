package com.kycox.game.constant.level.generator;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.constant.level.file.LevelLoader;
import com.kycox.game.constant.level.file.LevelParser;

class LevelGeneratorToolTest {
	@TempDir
	Path directory;

	@Test
	@DisplayName("le fichier écrit se relit en donnant le niveau généré")
	void writtenFileCanBeReadBack() throws IOException {
		var settings = GeneratorSettings.defaults().withWidth(17);
		var file = LevelGeneratorTool.write(5, settings, directory.resolve("levels"));
		assertThat(file.getFileName()).hasToString("generated-5.txt");
		var text = Files.readString(file);
		assertThat(LevelParser.parse("generated-5", text)).isEqualTo(LevelParser.parse("generated-5",
		        com.kycox.game.constant.level.file.LevelWriter.toText(LevelGenerator.generate(5, settings))));
	}

	@Test
	@DisplayName("le chargeur de niveaux lit le fichier écrit et le trouve jouable")
	void loaderReadsGeneratedFile() throws IOException {
		var settings = GeneratorSettings.defaults();
		LevelGeneratorTool.write(9, settings, directory.resolve("levels"));
		assertThat(new LevelLoader(directory).load("generated-9").rows())
		        .isEqualTo(LevelGenerator.generate(9, settings).rows());
	}

	@Test
	@DisplayName("ligne de commande : graine, largeur et dossier donnés, le niveau est écrit")
	void commandLineWritesTheLevel() throws IOException {
		var out = new ByteArrayOutputStream();
		var err = new ByteArrayOutputStream();

		var code = LevelGeneratorTool.run(new String[] { "11", "17", directory.toString() },
		        new PrintStream(out, true), new PrintStream(err, true));

		assertThat(code).isZero();
		assertThat(directory.resolve("generated-11.txt")).exists();
		assertThat(out.toString()).contains("generated-11.txt");
		assertThat(err.toString()).isEmpty();
	}

	@Test
	@DisplayName("ligne de commande : sans argument ou avec trop d'arguments, l'usage est affiché")
	void wrongArgumentsShowTheUsage() throws IOException {
		var err = new ByteArrayOutputStream();
		var errStream = new PrintStream(err, true);
		var out = new PrintStream(new ByteArrayOutputStream(), true);

		assertThat(LevelGeneratorTool.run(new String[0], out, errStream)).isEqualTo(1);
		assertThat(LevelGeneratorTool.run(new String[] { "1", "15", "x", "y" }, out, errStream)).isEqualTo(1);
		assertThat(err.toString()).contains("Usage : LevelGeneratorTool");
	}

	@Test
	@DisplayName("main avec de bons arguments écrit le niveau sans arrêter le programme")
	void mainWritesTheLevel() throws IOException {
		LevelGeneratorTool.main(new String[] { "12", "15", directory.toString() });

		assertThat(directory.resolve("generated-12.txt")).exists();
	}
}
