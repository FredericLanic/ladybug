package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LevelWriterTest {
	private static final String FULL = """
	        name: Niveau test
	        start: 1,1
	        regen: 3,1
	        megagums: 2
	        teleport: 0,1 <-> 4,1
	        slide: 2,1|2,2
	        hidden: 1,1-3,1
	        ---
	        #####
	        ..o..
	        #####
	        """;

	@Test
	@DisplayName("écrire puis relire un niveau complet donne le même niveau")
	void roundTripFull() {
		var level = LevelParser.parse("t", FULL);
		assertThat(LevelParser.parse("t", LevelWriter.toText(level))).isEqualTo(level);
	}

	@Test
	@DisplayName("le texte écrit est exactement celui du format")
	void exactText() {
		assertThat(LevelWriter.toText(LevelParser.parse("t", FULL))).isEqualTo(FULL);
	}

	@Test
	@DisplayName("megagums n'est écrit que s'il n'est pas nul")
	void noMegaGumsLineWhenZero() {
		var level = LevelParser.parse("t", "start: 1,1\nregen: 2,1\n---\n####\n#..#\n####");
		assertThat(LevelWriter.toText(level)).doesNotContain("megagums");
	}
}
