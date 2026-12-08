package com.kycox.game.constant.level.file;

import com.kycox.game.engine.maze.FileLevel;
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

	private static FileLevel demo() throws Exception {
		try (var in = HiddenDemoLevelTest.class.getResourceAsStream("/demo/hidden-demo.txt")) {
			return new FileLevel(LevelParser.parse("hidden-demo", new String(in.readAllBytes(), StandardCharsets.UTF_8)));
		}
	}

	@Test
	@DisplayName("La porte du niveau d'essai est en (2,3), juste devant le couloir caché")
	void doorIsRightBeforeTheHiddenCorridor() throws Exception {
		var level = demo();

		assertThat(level.getDoors()).containsExactly(new Position(2, 3));
		assertThat(level.getHiddenCells()).contains(new Position(3, 3));
		assertThat(level.getHiddenCells()).doesNotContain(new Position(2, 3));
	}

	@Test
	@DisplayName("Le départ de Ladybug et la renaissance des fantômes ne sont pas dans la zone cachée")
	void spawnsAreOutsideTheHiddenZone() throws Exception {
		var level = demo();

		assertThat(level.getHiddenCells()).doesNotContain(new Position(1, 1)).doesNotContain(new Position(5, 5));
	}

	@Test
	@DisplayName("Vu de l'extérieur, le niveau d'essai n'a plus de couloir caché : c'est un mur plein")
	void fromOutsideTheCorridorIsAWall() throws Exception {
		var snapshot = com.kycox.game.engine.model.GameSnapshotFactory
		        .mazeOf(com.kycox.game.testutil.LevelFixtures.mazeOf(demo()));
		var disguised = snapshot.disguised();

		for (var x = 3; x <= 7; x++) {
			assertThat(snapshot.cellAt(new Position(x, 3)).notAccessible()).as("réel (" + x + ",3)").isFalse();
			assertThat(disguised.cellAt(new Position(x, 3)).notAccessible()).as("déguisé (" + x + ",3)").isTrue();
		}
		assertThat(disguised.doors()).isEmpty();
	}
}
