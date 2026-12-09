package com.kycox.game.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.Position;

/**
 * Filet de sécurité de l'étape 7C : les bordures de chaque case des 8 niveaux,
 * telles que le jeu les calcule, comparées à une « photo » prise avant le
 * remplacement du masque de bits par {@code EnumSet<Border>}.
 *
 * <p>Pour régénérer la photo : {@code mvn test -Dtest=MazeBordersGoldenTest
 * -Dgolden.update=true}.</p>
 */
class MazeBordersGoldenTest {
	/** Fichier source de la photo, réécrit seulement par {@code -Dgolden.update=true}. */
	private static final Path GOLDEN = Path.of("src", "test", "resources", "golden", "maze-borders.txt");
	/**
	 * La photo lue par le classpath (8.5d-2) : le test la trouve aussi quand il tourne depuis un
	 * autre module, par le test-jar du cœur (PIT du desktop).
	 */
	private static final String GOLDEN_RESOURCE = "/golden/maze-borders.txt";

	@Test
	@DisplayName("Les bordures des 8 niveaux sont identiques à la photo de référence")
	void bordersMatchGolden() throws IOException {
		var actual = snapshot();
		if (Boolean.getBoolean("golden.update")) {
			Files.writeString(GOLDEN, actual, StandardCharsets.UTF_8);
			return;
		}
		try (var in = MazeBordersGoldenTest.class.getResourceAsStream(GOLDEN_RESOURCE)) {
			assertThat(in).as("photo de référence " + GOLDEN_RESOURCE).isNotNull();
			assertThat(actual).isEqualTo(new String(in.readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	/** Une ligne par niveau et par rangée ; un caractère hexadécimal par case (bits G=1, H=2, D=4, B=8). */
	private String snapshot() {
		var sb = new StringBuilder();
		IntStream.rangeClosed(1, 8).forEach(n -> {
			var level = LevelFixtures.level(n);
			var maze = LevelFixtures.mazeOf(level);
			sb.append("niveau ").append(n).append('\n');
			for (var y = 0; y < level.getNbrLines(); y++) {
				for (var x = 0; x < level.getNbrBlocksByLine(); x++) {
					var b = maze.getScreenBlock(new Position(x, y));
					var v = (b.isBorderLeft() ? 1 : 0) + (b.isBorderUp() ? 2 : 0)
					        + (b.isBorderRight() ? 4 : 0) + (b.isBorderDown() ? 8 : 0);
					sb.append(Integer.toHexString(v));
				}
				sb.append('\n');
			}
		});
		return sb.toString();
	}
}
