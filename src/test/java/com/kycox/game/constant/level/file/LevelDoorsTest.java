package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

/** Les portes d'un niveau : ligne {@code door: x,y} (étape 7 bis.1). */
class LevelDoorsTest {
	private static final String LEVEL = """
	        name: porte
	        start: 1,1
	        regen: 3,1
	        door: 2,2
	        ---
	        #####
	        #...#
	        #.#.#
	        #...#
	        #####
	        """;

	private static java.util.List<String> errors(String text) {
		return LevelValidator.validate(LevelParser.parse("t", text));
	}

	@Test
	@DisplayName("la ligne door est lue ; sans elle, le niveau n'a pas de porte")
	void parsesDoors() {
		assertThat(LevelParser.parse("t", LEVEL).doors()).containsExactly(new Position(2, 2));
		assertThat(LevelParser.parse("t", LEVEL.replace("door: 2,2\n", "")).doors()).isEmpty();
	}

	@Test
	@DisplayName("door se répète")
	void doorsRepeat() {
		var text = LEVEL.replace("door: 2,2\n", "door: 2,2\ndoor: 2,0\n");
		assertThat(LevelParser.parse("t", text).doors()).containsExactly(new Position(2, 2), new Position(2, 0));
	}

	@Test
	@DisplayName("écrire puis relire un niveau avec porte donne le même niveau")
	void roundTrip() {
		var level = LevelParser.parse("t", LEVEL);
		assertThat(LevelParser.parse("t", LevelWriter.toText(level))).isEqualTo(level);
	}

	@Test
	@DisplayName("un niveau avec une porte bien placée est valide")
	void validDoor() {
		assertThat(errors(LEVEL)).isEmpty();
	}

	/** Un labyrinthe fermé derrière deux portes : on y entre par l'une, on en sort par l'autre. */
	private static final String TWO_DOORS = """
	        name: labyrinthe
	        start: 1,1
	        regen: 7,1
	        door: 3,2
	        door: 5,2
	        ---
	        #########
	        #.......#
	        #.#####.#
	        #.#...#.#
	        #########
	        """;

	/** Un labyrinthe en impasse : une seule porte, la zone est fermée de partout ailleurs. */
	private static final String DEAD_END = """
	        name: impasse
	        start: 1,1
	        regen: 3,1
	        door: 2,2
	        ---
	        #####
	        #...#
	        #####
	        #...#
	        #####
	        """;

	@Test
	@DisplayName("un raccourci dans un mur, un labyrinthe à deux portes et un labyrinthe en impasse sont valides")
	void shortcutClosedMazeAndDeadEnd() {
		assertThat(errors(LEVEL)).isEmpty();
		assertThat(errors(TWO_DOORS)).isEmpty();
		assertThat(errors(DEAD_END)).isEmpty();
	}

	@Test
	@DisplayName("les gommes d'un labyrinthe fermé sont un bonus : elles ne comptent pas pour le niveau")
	void gumsBehindDoorsAreABonus() {
		assertThat(errors(DEAD_END)).isEmpty(); // 3 gommes derrière la porte, inaccessibles porte fermée
		assertThat(LevelParser.parse("t", DEAD_END).rows().get(3)).contains(".");
	}

	@Test
	@DisplayName("derrière une porte, une zone fermée avec un carré de 2×2 cases libres n'est pas un labyrinthe")
	void closedZoneWithAnOpenSquareIsNotAMaze() {
		var wide = """
		        name: carre
		        start: 1,1
		        regen: 3,1
		        door: 2,2
		        ---
		        #####
		        #...#
		        #####
		        #...#
		        #...#
		        #####
		        """;
		assertThat(errors(wide)).anyMatch(e -> e.contains("pas un labyrinthe"));
	}

	@Test
	@DisplayName("une porte doit être un mur de la grille, dans la grille, unique et relier deux cases libres")
	void invalidDoors() {
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 1,1"))).anyMatch(e -> e.contains("écrite #"));
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 9,9"))).anyMatch(e -> e.contains("hors de la grille"));
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 2,2\ndoor: 2,2"))).anyMatch(e -> e.contains("deux fois"));
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 2,0"))).anyMatch(e -> e.contains("ne relie rien"));
	}
}
