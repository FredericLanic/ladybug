package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.tools.Position;

/** Les gommes d'une zone cachée sont un bonus : hors fin de niveau, hors pourcentage (chemins cachés). */
class HiddenGumsBonusTest {
	private static final String LEVEL = """
	        name: bonus
	        start: 1,1
	        regen: 5,5
	        door: 2,3
	        hidden: 3,3-7,3
	        ---
	        ###########
	        #.........#
	        #.#######.#
	        #.#.....#.#
	        #.#######.#
	        #.........#
	        ###########
	        """;
	/** Les gommes hors zone cachée : 9 + 2 + 2 + 2 + 9 = 24 (la porte est un mur). */
	private static final int NORMAL_GUMS = 24;

	private Maze maze;

	@BeforeEach
	void setUp() {
		var level = new FileLevel(LevelParser.parse("test", LEVEL));
		maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, false);
	}

	@Test
	@DisplayName("Les gommes de la zone cachée ne comptent pas dans le total du niveau")
	void hiddenGumsAreNotCounted() {
		assertThat(maze.getNbrBlocksWithPoint()).isEqualTo(NORMAL_GUMS);
		assertThat(maze.getScreenBlock(new Position(5, 3)).isPoint()).isTrue(); // elle existe bien, et se mange
	}

	@Test
	@DisplayName("Manger une gomme cachée ne change ni le total ni le pourcentage")
	void eatingAHiddenGumChangesNothing() {
		maze.getScreenBlock(new Position(5, 3)).removePoint();

		assertThat(maze.getNbrBlocksWithPoint()).isEqualTo(NORMAL_GUMS);
		assertThat(maze.getPercentageEatenPoint()).isZero();
	}

	@Test
	@DisplayName("Le niveau est fini quand les gommes normales sont mangées, même s'il reste des gommes cachées")
	void levelEndsWithoutTheHiddenGums() {
		for (var x = 0; x < 11; x++) {
			for (var y = 0; y < 7; y++) {
				var block = maze.getScreenBlock(new Position(x, y));
				if (block.isPoint() && !(y == 3 && x >= 3 && x <= 7)) {
					block.removePoint();
				}
			}
		}

		assertThat(maze.getNbrBlocksWithPoint()).isZero();
		assertThat(maze.getScreenBlock(new Position(4, 3)).isPoint()).isTrue();
	}

	@Test
	@DisplayName("Une gomme tirée au hasard n'est jamais dans la zone cachée")
	void randomGumIsNeverHidden() {
		for (var i = 0; i < 200; i++) {
			var pos = maze.getRandomPosOnAPoint();
			assertThat(pos.y() == 3 && pos.x() >= 3 && pos.x() <= 7).isFalse();
		}
	}
}
