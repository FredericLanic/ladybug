package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Les 8 fichiers {@code levels/level-N.txt} du jeu, chargés comme en jeu (sans
 * dossier à côté du jar, donc depuis le classpath) : ils doivent passer
 * {@link LevelValidator} (via {@link LevelLoader}) et avoir les caractéristiques
 * des niveaux d'origine.
 */
class LevelFilesTest {
	private static final int LEVEL_COUNT = 8;

	static Stream<Arguments> levelNumbers() {
		return IntStream.rangeClosed(1, LEVEL_COUNT).mapToObj(Arguments::of);
	}

	private static LevelFile load(int number) {
		return new LevelLoader(Path.of("target", "no-external-levels")).load("level-" + number);
	}

	@ParameterizedTest(name = "level-{0}")
	@MethodSource("levelNumbers")
	@DisplayName("Le fichier est jouable, de 15 × 15 cases, avec 2 méga-gommes tirées au hasard")
	void fileIsPlayable(int number) {
		var level = load(number);
		assertThat(LevelValidator.validate(level)).isEmpty();
		assertThat(level.width()).isEqualTo(15);
		assertThat(level.height()).isEqualTo(15);
		assertThat(level.randomMegaGums()).isEqualTo(2);
	}

	@ParameterizedTest(name = "level-{0}")
	@MethodSource("levelNumbers")
	@DisplayName("Les niveaux 1 à 4 ont une paire de téléporteurs, les niveaux 5 à 8 aucune")
	void teleportersAsInTheOriginalLevels(int number) {
		assertThat(load(number).teleports()).hasSize(number <= 4 ? 1 : 0);
	}

	@Test
	@DisplayName("Il y a exactement 8 niveaux, dans l'ordre level-1 à level-8")
	void eightLevelsInOrder() {
		var levels = new LevelLoader(Path.of("target", "no-external-levels")).loadAll();
		assertThat(levels).hasSize(LEVEL_COUNT);
		for (var i = 0; i < LEVEL_COUNT; i++) {
			assertThat(levels.get(i).name()).isEqualTo("Niveau " + (i + 1));
		}
	}
}
