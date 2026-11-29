package com.kycox.game.constant.level.file;

import java.nio.file.Path;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.kycox.game.testutil.LevelFixtures;

/**
 * Les 8 fichiers {@code levels/level-N.txt} du jeu : chargés comme en jeu (sans
 * dossier à côté du jar, donc depuis le classpath), validés par
 * {@link LevelValidator} (via {@link LevelLoader}), et identiques aux anciens
 * niveaux écrits en Java.
 */
class LevelFilesTest {
	static Stream<Arguments> levelNumbers() {
		return IntStream.rangeClosed(1, LevelFixtures.activeLevels().size()).mapToObj(Arguments::of);
	}

	@ParameterizedTest(name = "level-{0}")
	@MethodSource("levelNumbers")
	@DisplayName("Le fichier est jouable et identique à l'ancien niveau Java")
	void fileMatchesLegacyLevel(int number) {
		var loaded = new LevelLoader(Path.of("target", "no-external-levels")).load("level-" + number);
		var legacy = LevelFixtures.activeLevels().get(number - 1);
		FileLevelTest.assertSameLevel(legacy, new FileLevel(loaded));
	}
}
