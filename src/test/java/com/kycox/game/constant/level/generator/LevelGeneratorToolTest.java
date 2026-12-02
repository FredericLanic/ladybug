package com.kycox.game.constant.level.generator;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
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
}
