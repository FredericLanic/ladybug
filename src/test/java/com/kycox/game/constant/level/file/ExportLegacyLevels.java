package com.kycox.game.constant.level.file;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.kycox.game.testutil.LevelFixtures;

/**
 * Outil jetable de l'étape 7B : écrit {@code src/main/resources/levels/level-N.txt}
 * à partir des anciennes classes de niveau.
 *
 * <p>Il ne tourne que sur demande :
 * <pre>mvn -q test -Dtest=ExportLegacyLevels -DexportLevels=true</pre>
 * Il disparaît avec les anciennes classes (7B.5) ; {@link LevelWriter}, lui, reste.
 */
class ExportLegacyLevels {
	@Test
	@EnabledIfSystemProperty(named = "exportLevels", matches = "true")
	void export() throws IOException {
		var directory = Path.of("src", "main", "resources", LevelLoader.LEVELS_DIRECTORY);
		Files.createDirectories(directory);
		var levels = LevelFixtures.activeLevels();
		for (var i = 0; i < levels.size(); i++) {
			var number = i + 1;
			var file = LegacyLevelConverter.toLevelFile("Niveau " + number, levels.get(i));
			Files.writeString(directory.resolve("level-" + number + LevelLoader.EXTENSION), LevelWriter.toText(file),
			        StandardCharsets.UTF_8);
		}
	}
}
