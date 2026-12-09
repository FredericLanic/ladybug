package com.kycox.game.constant.level.generator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.kycox.game.constant.level.file.HiddenZone;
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

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines : chaque téléporteur est au bout d'un tunnel horizontal (murs au-dessus et au-dessous)")
	void teleportersAreAtTheEndOfAHorizontalTunnel(int width) {
		var settings = GeneratorSettings.builder().width(width).teleportPairs(2).build();
		IntStream.range(0, SEEDS).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			assertThat(level.teleports()).as("graine %d", seed).hasSize(2);
			level.teleports().forEach(pair -> {
				for (var end : List.of(pair.first(), pair.second())) {
					var inside = end.x() == 0 ? 1 : -1;
					assertThat(isOpen(level, end.x(), end.y())).as("graine %d, %s", seed, end).isTrue();
					assertThat(isOpen(level, end.x() + inside, end.y())).as("graine %d, %s vers l'intérieur", seed, end)
					        .isTrue();
					assertThat(isOpen(level, end.x(), end.y() - 1)).as("graine %d, %s au-dessus", seed, end).isFalse();
					assertThat(isOpen(level, end.x(), end.y() + 1)).as("graine %d, %s au-dessous", seed, end).isFalse();
				}
			});
		});
	}

	@Test
	@DisplayName("avec maxDeadEnds = 0, aucun cul-de-sac")
	void noDeadEndsWhenZero() {
		var settings = GeneratorSettings.builder().maxDeadEnds(0).build();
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
		        teleport: 0,10 <-> 14,10
		        ---
		        .......#.......
		        .#.#.#.#.#.#.#.
		        ...#.......#...
		        .###.#####.###.
		        .......#.......
		        ##.#.#.#.#.#.##
		        ...#.#.#.#.#...
		        .###.#.#.#.###.
		        .....#.#.#.....
		        ##.###.#.###.##
		        .....#.#.#.....
		        ##.#.#.#.#.#.##
		        ...#.#...#.#...
		        .#.#.#.#.#.#.#.
		        .......#.......
		        """;
		assertThat(LevelWriter.toText(LevelGenerator.generate(42, GeneratorSettings.defaults())))
		        .isEqualTo(expected);
	}

	// ---------------------------------------------------------------- portes (7 bis, sous-étape 5)

	private static GeneratorSettings withDoors(int width, int doors) {
		return GeneratorSettings.defaults().withWidth(width).withSecretDoors(doors);
	}

	@Test
	@DisplayName("sans porte demandée, aucun niveau n'a de porte (réglage par défaut)")
	void noDoorByDefault() {
		assertThat(GeneratorSettings.defaults().secretDoors()).isZero();
		IntStream.range(0, 100).forEach(
		        seed -> assertThat(LevelGenerator.generate(seed, GeneratorSettings.defaults()).doors()).as("graine %d", seed).isEmpty());
	}

	@Test
	@DisplayName("avec 0 porte, le niveau est exactement celui d'avant (même tirage)")
	void zeroDoorsLeavesTheLevelUnchanged() {
		var before = GeneratorSettings.defaults();
		var withZero = before.withSecretDoors(0);

		IntStream.range(0, 100).forEach(
		        seed -> assertThat(LevelGenerator.generate(seed, withZero)).as("graine %d", seed).isEqualTo(LevelGenerator.generate(seed, before)));
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines avec 3 portes : le validateur n'a rien à redire")
	void validatorAcceptsLevelsWithDoors(int width) {
		var settings = withDoors(width, 3);
		IntStream.range(0, SEEDS).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			assertThat(LevelValidator.validate(level)).as("graine %d", seed).isEmpty();
		});
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("avec des portes, il y en a au moins une et au plus deux par tirage")
	void doorCountIsBetweenOneAndTwoPerDraw(int width) {
		var settings = withDoors(width, 3);
		IntStream.range(0, 200).forEach(seed -> {
			var doors = LevelGenerator.generate(seed, settings).doors();
			assertThat(doors.size()).as("graine %d", seed).isBetween(1, 6);
		});
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("chaque porte est un mur de la grille, entre deux cases libres, jamais deux fois la même")
	void everyDoorIsAWallBetweenTwoFreeCells(int width) {
		var settings = withDoors(width, 3);
		IntStream.range(0, 200).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			assertThat(level.doors()).as("graine %d", seed).doesNotHaveDuplicates();
			for (var door : level.doors()) {
				assertThat(isOpen(level, door.x(), door.y())).as("graine %d, porte %s est un mur", seed, door).isFalse();
				var horizontal = isOpen(level, door.x() - 1, door.y()) && isOpen(level, door.x() + 1, door.y());
				var vertical = isOpen(level, door.x(), door.y() - 1) && isOpen(level, door.x(), door.y() + 1);
				assertThat(horizontal || vertical).as("graine %d, porte %s sépare deux cases libres", seed, door).isTrue();
			}
		});
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("les portes sont symétriques gauche-droite, comme le labyrinthe")
	void doorsAreSymmetric(int width) {
		var settings = withDoors(width, 3);
		IntStream.range(0, 200).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			var doors = new java.util.HashSet<>(level.doors());
			for (var door : level.doors()) {
				assertThat(doors).as("graine %d, miroir de %s", seed, door)
				        .contains(new com.kycox.game.tools.Position(width - 1 - door.x(), door.y()));
			}
		});
	}

	@Test
	@DisplayName("les portes ne sont ni au départ de Ladybug ni au point de régénération des fantômes")
	void doorsAreNotOnTheSpawns() {
		var settings = withDoors(15, 3);
		IntStream.range(0, 200).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			assertThat(level.doors()).as("graine %d", seed).doesNotContain(level.ladybugStart(), level.ghostRegen());
		});
	}

	@Test
	@DisplayName("la même graine et les mêmes réglages donnent les mêmes portes")
	void doorsAreDeterministic() {
		var settings = withDoors(17, 2);

		assertThat(LevelGenerator.generate(11, settings).doors()).isEqualTo(LevelGenerator.generate(11, settings).doors());
	}

	@Test
	@DisplayName("avec des portes, le niveau reste le même labyrinthe : seuls des murs deviennent des portes")
	void doorsDoNotChangeTheGrid() {
		var plain = GeneratorSettings.defaults();
		var withDoors = plain.withSecretDoors(3);

		IntStream.range(0, 100).forEach(seed -> assertThat(LevelGenerator.generate(seed, withDoors).rows())
		        .as("graine %d", seed).isEqualTo(LevelGenerator.generate(seed, plain).rows()));
	}

	@Test
	@DisplayName("un nombre de portes négatif est refusé")
	void negativeDoorCountIsRejected() {
		assertThatThrownBy(() -> GeneratorSettings.defaults().withSecretDoors(-1))
		        .isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("le fichier écrit contient les portes et se relit à l'identique")
	void doorsSurviveWriteAndParse() {
		var level = LevelGenerator.generate(5, withDoors(15, 3));

		var text = LevelWriter.toText(level);

		assertThat(text).contains("door: ");
		assertThat(com.kycox.game.constant.level.file.LevelParser.parse(level.name(), text).doors())
		        .containsExactlyInAnyOrderElementsOf(level.doors());
	}

	// ---------------------------------------------------------------- cachettes (7 bis, sous-étape 5)

	private static GeneratorSettings withPockets(int width, int pockets) {
		return GeneratorSettings.defaults().withWidth(width).withHiddenPockets(pockets);
	}

	@Test
	@DisplayName("sans cachette demandée, aucun niveau n'a de zone cachée (réglage par défaut)")
	void noHiddenZoneByDefault() {
		assertThat(GeneratorSettings.defaults().hiddenPockets()).isZero();
		IntStream.range(0, 100).forEach(seed -> assertThat(LevelGenerator.generate(seed, GeneratorSettings.defaults())
		        .hiddenZones()).as("graine %d", seed).isEmpty());
	}

	@Test
	@DisplayName("avec 0 cachette, le niveau est exactement celui d'avant, portes comprises")
	void zeroPocketsLeavesTheLevelUnchanged() {
		var before = GeneratorSettings.builder().secretDoors(2).build();

		IntStream.range(0, 100).forEach(seed -> assertThat(LevelGenerator.generate(seed, before.withHiddenPockets(0)))
		        .as("graine %d", seed).isEqualTo(LevelGenerator.generate(seed, before)));
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines avec 2 cachettes : le validateur n'a rien à redire")
	void validatorAcceptsLevelsWithPockets(int width) {
		var settings = withPockets(width, 2);
		IntStream.range(0, SEEDS).forEach(seed -> assertThat(LevelValidator.validate(LevelGenerator.generate(seed, settings)))
		        .as("graine %d", seed).isEmpty());
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("500 graines avec 3 portes et 2 cachettes : le validateur n'a rien à redire")
	void validatorAcceptsDoorsAndPocketsTogether(int width) {
		var settings = withPockets(width, 2).withSecretDoors(3);
		IntStream.range(0, SEEDS).forEach(seed -> assertThat(LevelValidator.validate(LevelGenerator.generate(seed, settings)))
		        .as("graine %d", seed).isEmpty());
	}

	@Test
	@DisplayName("les cachettes sont réellement générées : beaucoup de graines en ont, avec une zone d'une case")
	void pocketsAreReallyGenerated() {
		var settings = withPockets(17, 2);
		var withPockets = IntStream.range(0, 200).filter(seed -> !LevelGenerator.generate(seed, settings).hiddenZones().isEmpty()).count();

		assertThat(withPockets).isGreaterThan(50);
		IntStream.range(0, 200).forEach(seed -> LevelGenerator.generate(seed, settings).hiddenZones()
		        .forEach(zone -> assertThat(zone.cells()).as("graine %d", seed).hasSize(1)));
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("une cachette est une case libre avec une gomme, murée de tous côtés sauf par une porte")
	void aPocketIsClosedExceptByItsDoor(int width) {
		var settings = withPockets(width, 3);
		IntStream.range(0, 200).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			for (var zone : level.hiddenZones()) {
				var cell = zone.from();
				assertThat(level.cellAt(cell)).as("graine %d, gomme cachée en %s", seed, cell).isEqualTo(LevelFile.GUM);
				var doorsAround = 0;
				for (var d : new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
					var next = cell.translate(d[0], d[1]);
					assertThat(isOpen(level, next.x(), next.y())).as("graine %d, voisine %s de la cachette", seed, next).isFalse();
					if (level.doors().contains(next)) {
						doorsAround++;
					}
				}
				assertThat(doorsAround).as("graine %d, portes autour de %s", seed, cell).isBetween(1, 2);
			}
		});
	}

	@ParameterizedTest
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("les cachettes sont symétriques gauche-droite")
	void pocketsAreSymmetric(int width) {
		var settings = withPockets(width, 3);
		IntStream.range(0, 200).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			var cells = level.hiddenZones().stream().map(HiddenZone::from).collect(java.util.stream.Collectors.toSet());
			for (var cell : cells) {
				assertThat(cells).as("graine %d, miroir de %s", seed, cell)
				        .contains(new com.kycox.game.tools.Position(width - 1 - cell.x(), cell.y()));
			}
		});
	}

	@Test
	@DisplayName("une cachette ne change que sa case : le reste de la grille est celui d'avant")
	void pocketsOnlyChangeTheirOwnCell() {
		var plain = GeneratorSettings.defaults().withWidth(17);
		var withPockets = plain.withHiddenPockets(3);

		IntStream.range(0, 100).forEach(seed -> {
			var before = LevelGenerator.generate(seed, plain);
			var after = LevelGenerator.generate(seed, withPockets);
			var cells = after.hiddenZones().stream().map(HiddenZone::from).collect(java.util.stream.Collectors.toSet());
			for (var y = 0; y < before.height(); y++) {
				for (var x = 0; x < before.width(); x++) {
					if (!cells.contains(new com.kycox.game.tools.Position(x, y))) {
						assertThat(after.rows().get(y).charAt(x)).as("graine %d (%d,%d)", seed, x, y)
						        .isEqualTo(before.rows().get(y).charAt(x));
					}
				}
			}
		});
	}

	@Test
	@DisplayName("les cachettes ne sont ni au départ de Ladybug ni au point de régénération")
	void pocketsAreNotOnTheSpawns() {
		var settings = withPockets(15, 3);
		IntStream.range(0, 200).forEach(seed -> {
			var level = LevelGenerator.generate(seed, settings);
			var cells = level.hiddenZones().stream().map(HiddenZone::from).toList();
			assertThat(cells).as("graine %d", seed).doesNotContain(level.ladybugStart(), level.ghostRegen());
		});
	}

	@Test
	@DisplayName("la même graine et les mêmes réglages donnent les mêmes cachettes")
	void pocketsAreDeterministic() {
		var settings = withPockets(19, 2).withSecretDoors(2);

		assertThat(LevelGenerator.generate(23, settings)).isEqualTo(LevelGenerator.generate(23, settings));
	}

	@Test
	@DisplayName("un nombre de cachettes négatif est refusé")
	void negativePocketCountIsRejected() {
		assertThatThrownBy(() -> GeneratorSettings.defaults().withHiddenPockets(-1))
		        .isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("le fichier écrit contient les zones cachées et se relit à l'identique")
	void pocketsSurviveWriteAndParse() {
		var level = IntStream.range(0, 50).mapToObj(seed -> LevelGenerator.generate(seed, withPockets(15, 3)))
		        .filter(l -> !l.hiddenZones().isEmpty()).findFirst().orElseThrow();

		var text = LevelWriter.toText(level);
		var parsed = com.kycox.game.constant.level.file.LevelParser.parse(level.name(), text);

		assertThat(text).contains("hidden: ");
		assertThat(parsed.hiddenZones()).containsExactlyInAnyOrderElementsOf(level.hiddenZones());
		assertThat(parsed.doors()).containsExactlyInAnyOrderElementsOf(level.doors());
	}

	@Test
	@DisplayName("les propriétés système règlent les portes et les cachettes ; sans elles, rien (comme avant)")
	void systemPropertiesSetDoorsAndPockets() {
		var doors = GeneratorSettings.SECRET_DOORS_PROPERTY;
		var pockets = GeneratorSettings.HIDDEN_POCKETS_PROPERTY;
		var oldDoors = System.getProperty(doors);
		var oldPockets = System.getProperty(pockets);
		try {
			System.clearProperty(doors);
			System.clearProperty(pockets);
			assertThat(GeneratorSettings.fromSystemProperties()).isEqualTo(GeneratorSettings.defaults());

			System.setProperty(doors, "2");
			System.setProperty(pockets, "3");
			assertThat(GeneratorSettings.fromSystemProperties().secretDoors()).isEqualTo(2);
			assertThat(GeneratorSettings.fromSystemProperties().hiddenPockets()).isEqualTo(3);

			System.setProperty(doors, "-4");
			System.setProperty(pockets, "pas un nombre");
			assertThat(GeneratorSettings.fromSystemProperties()).isEqualTo(GeneratorSettings.defaults());
		} finally {
			restore(doors, oldDoors);
			restore(pockets, oldPockets);
		}
	}

	private static void restore(String key, String value) {
		if (value == null) {
			System.clearProperty(key);
		} else {
			System.setProperty(key, value);
		}
	}
}
