package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

/** Le niveau d'essai des chemins cachés : une porte, puis un couloir caché derrière. */
class HiddenDemoLevelTest {

	@Test
	@DisplayName("Le niveau d'essai est valide et sa zone cachée est bien lue")
	void demoLevelIsValid() throws Exception {
		try (var in = getClass().getResourceAsStream("/demo/hidden-demo.txt")) {
			var file = LevelParser.parse("hidden-demo", new String(in.readAllBytes(), StandardCharsets.UTF_8));

			assertThat(LevelValidator.validate(file)).isEmpty();
			assertThat(new FileLevel(file).getHiddenCells()).isEqualTo(Set.of(new Position(3, 3),
			        new Position(4, 3), new Position(5, 3), new Position(6, 3), new Position(7, 3)));
		}
	}
}
