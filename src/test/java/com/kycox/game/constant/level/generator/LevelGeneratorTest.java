package com.kycox.game.constant.level.generator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.kycox.game.constant.level.file.LevelFile;
import com.kycox.game.constant.level.file.LevelValidator;
import com.kycox.game.constant.level.file.LevelWriter;

class LevelGeneratorTest {
	private static final int SEEDS = 500;

	private static boolean isOpen(LevelFile level, int x, int y) {
		return x >= 0 && x < level.width() && y >= 0 && y < level.height() && level.rows().get(y).charAt(x) != '#';
	}

	/** Nombre de cases ouvertes voisines (haut, bas, gauche, droite). */
	private static int openNeighbours(LevelFile level, int x, int y) {
		return (isOpen(level, x + 1, y) ? 1 : 0) + (isOpen(level, x - 1, y) ? 1 : 0)
		        + (isOpen(level, x, y + 1) ? 1 : 0) + (isOpen(level, x, y - 1) ? 1 : 0);
	}

	/** Les culs-de-sac : cases ouvertes à une seule voisine, hors bord (là, c'est un téléporteur). */
	private static int countDeadEnds(LevelFile level) {
		var count = 0;
		for (var y = 0; y < level.height(); y++) {
			for (var x = 1; x < level.width() - 1; x++) {
				if (isOpen(level, x, y) && openNeighbours(level, x, y) == 1) {
					count++;
				}
			}
		}
		return count;
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines : le validateur n'a rien à redire")
	void validatorAcceptsEverything(int width) {
		var settings = GeneratorSettings.defaults().withWidth(width);
		IntStream.range(0, SEEDS).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			assertThat(LevelValidator.validate(level)).as("graine %d", seed).isEmpty();
			assertThat(level.width()).isEqualTo(width);
			assertThat(level.height()).isEqualTo(GeneratorSettings.HEIGHT);
		});
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines : le labyrinthe est symétrique gauche-droite")
	void isSymmetric(int width) {
		var settings = GeneratorSettings.defaults().withWidth(width);
		IntStream.range(0, SEEDS).forEach(seed -> {
			for (var row : LevelGenerator.generate(seed, settings).rows()) {
				assertThat(new StringBuilder(row).reverse().toString()).as("graine %d", seed).isEqualTo(row);
			}
		});
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines : jamais de zone ouverte de 2 x 2")
	void noOpenSquare(int width) {
		var settings = GeneratorSettings.defaults().withWidth(width);
		IntStream.range(0, SEEDS).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			for (var y = 0; y < level.height() - 1; y++) {
				for (var x = 0; x < level.width() - 1; x++) {
					assertThat(isOpen(level, x, y) && isOpen(level, x + 1, y) && isOpen(level, x, y + 1)
					        && isOpen(level, x + 1, y + 1)).as("graine %d en %d,%d", seed, x, y).isFalse();
				}
			}
		});
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines : au plus maxDeadEnds culs-de-sac")
	void deadEndsAreLimited(int width) {
		var settings = GeneratorSettings.defaults().withWidth(width);
		IntStream.range(0, SEEDS).forEach(seed -> assertThat(countDeadEnds(LevelGenerator.generate(seed, settings)))
		        .as("graine %d", seed).isLessThanOrEqualTo(settings.maxDeadEnds()));
	}

	@Test
	@DisplayName("avec maxDeadEnds = 0, aucun cul-de-sac")
	void noDeadEndsWhenZero() {
		var settings = new GeneratorSettings(15, 0, 3, 0.15, 1, 4);
		IntStream.range(0, 200).forEach(
		        seed -> assertThat(countDeadEnds(LevelGenerator.generate(seed, settings))).as("graine %d", seed).isZero());
	}

	@Test
	@DisplayName("la même graine donne le même niveau, une autre graine un autre niveau")
	void deterministic() {
		var settings = GeneratorSettings.defaults();
		assertThat(LevelGenerator.generate(7, settings)).isEqualTo(LevelGenerator.generate(7, settings));
		assertThat(LevelGenerator.generate(7, settings).rows())
		        .isNotEqualTo(LevelGenerator.generate(8, settings).rows());
	}

	@Test
	@DisplayName("une largeur impossible est refusée")
	void badWidth() {
		assertThatThrownBy(() -> GeneratorSettings.defaults().withWidth(16))
		        .isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("graine 42 en 15 x 15 : texte exact")
	void goldenSeed42() {
		var expected = """
		        name: Niveau généré 42
		        start: 7,12
		        regen: 7,2
		        megagums: 4
		        teleport: 0,8 <-> 14,8
		        ---
		        .......#.......
		        .###.#.#.#.###.
		        .###.......###.
		        .#####.#.#####.
		        .......#.......
		        ##.#.#.#.#.#.##
		        .....#.#.#.....
		        .#.###.#.###.#.
		        ...............
		        ##.###.#.###.##
		        .......#.......
		        .#.#.#####.#.#.
		        ...#.......#...
		        .#.###.#.###.#.
		        .......#.......
		        """;
		assertThat(LevelWriter.toText(LevelGenerator.generate(42, GeneratorSettings.defaults())))
		        .isEqualTo(expected);
	}
}
