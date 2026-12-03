package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.engine.maze.ManageLevel;
import com.kycox.game.engine.maze.Maze;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.tools.Position;

/** La photo du labyrinthe montre les portes et leur ouverture (étape 7 bis.1). */
class GameSnapshotDoorsTest {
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
	private static final Position DOOR = new Position(2, 2);

	private static Maze maze() {
		var maze = new Maze(new ManageLevel(List.of(new FileLevel(LevelParser.parse("test", LEVEL)))));
		maze.setLevelMap(1, false);
		return maze;
	}

	@Test
	void closedDoorIsInTheSnapshotWithZeroOpenness() {
		assertThat(GameSnapshotFactory.mazeOf(maze()).doors()).containsExactly(new DoorSnapshot(DOOR, 0.0));
	}

	@Test
	void snapshotFollowsTheDrawnOpenness() {
		var maze = maze();
		maze.setDoorOpenness(DOOR, 0.3);

		assertThat(GameSnapshotFactory.mazeOf(maze).doors()).containsExactly(new DoorSnapshot(DOOR, 0.3));
	}

	@Test
	void newLevelStartsWithClosedDoors() {
		var maze = maze();
		maze.setDoorOpenness(DOOR, 1.0);

		maze.setLevelMap(1, false);

		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.0);
	}

	@Test
	void levelWithoutDoorHasNoDoorSnapshot() {
		var level = new FileLevel(LevelParser.parse("test", LEVEL.replace("door: 2,2\n", "")));
		var maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, false);

		assertThat(GameSnapshotFactory.mazeOf(maze).doors()).isEmpty();
	}
}
