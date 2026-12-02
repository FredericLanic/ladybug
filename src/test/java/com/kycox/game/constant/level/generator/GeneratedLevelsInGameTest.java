package com.kycox.game.constant.level.generator;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelsConfiguration;
import com.kycox.game.engine.maze.Maze;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.dijkstra.Dijkstra;

/**
 * Étape 7F-3 : les niveaux inventés après le dernier fichier, tels que le jeu
 * les reçoit ({@link LevelsConfiguration}), se chargent dans le {@link Maze}, sont
 * entièrement accessibles et se parcourent avec le plus court chemin du jeu.
 */
class GeneratedLevelsInGameTest {
	@ParameterizedTest
	@ValueSource(ints = { 9, 10, 11, 20, 50, 200 })
	@DisplayName("un niveau inventé se charge dans le labyrinthe et se parcourt")
	void generatedLevelIsPlayable(int number) {
		var manageLevel = new LevelsConfiguration().manageLevel();
		var maze = new Maze(manageLevel);
		maze.setLevelMap(number, false);

		var level = maze.getCurrentLevel();
		assertThat(level).isInstanceOf(FileLevel.class);
		assertThat(((FileLevel) level).file().name()).contains(String.valueOf(number));

		var start = level.getInitLadybugBlockPos();
		var regen = level.getGhostRegenerateBlockPoint();
		var reachable = LevelFixtures.distancesFrom(start, maze);
		var gumCells = maze.getScreenBlocks().stream().filter(b -> !b.isNotAccessible())
		        .map(b -> b.getCoordinate()).toList();
		assertThat(reachable.keySet()).as("niveau %d : cases accessibles depuis le départ", number)
		        .containsAll(gumCells);
		assertThat(Dijkstra.getShorterWay(regen, start, maze)).as("chemin régénération -> départ").isNotEmpty();
		assertThat(manageLevel.getLevel(number)).as("même niveau d'un appel à l'autre").isSameAs(level);
	}
}
