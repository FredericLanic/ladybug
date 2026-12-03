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

	@Test
	@DisplayName("une porte doit être un mur de la grille, dans la grille, unique et relier deux cases libres")
	void invalidDoors() {
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 1,1"))).anyMatch(e -> e.contains("écrite #"));
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 9,9"))).anyMatch(e -> e.contains("hors de la grille"));
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 2,2\ndoor: 2,2"))).anyMatch(e -> e.contains("deux fois"));
		assertThat(errors(LEVEL.replace("door: 2,2", "door: 2,0"))).anyMatch(e -> e.contains("ne relie rien"));
	}
}
