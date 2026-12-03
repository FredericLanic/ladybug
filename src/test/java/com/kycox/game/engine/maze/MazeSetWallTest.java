package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.tools.Position;

/** Ouvrir et fermer un mur en cours de partie (étape 7 bis.0). */
class MazeSetWallTest {
	/** Grille 5×3 : un mur au centre, deux cases vides (sans gomme) en haut et en bas de la colonne 2. */
	private static final String LEVEL = """
	        name: test
	        start: 0,1
	        regen: 4,1
	        ---
	        .. ..
	        ..#..
	        .. ..
	        """;
	private static final Position WALL = new Position(2, 1);
	private static final Position TOP = new Position(2, 0);
	private static final Position BOTTOM = new Position(2, 2);

	private Maze maze;
	private final List<MazeChangeEvent> events = new ArrayList<>();

	@BeforeEach
	void setUp() {
		var level = new FileLevel(LevelParser.parse("test", LEVEL));
		maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, false);
		maze.addListener(events::add);
	}

	@Test
	void openingAWallFreesTheCellAndRecomputesBorders() {
		var versionBefore = maze.getLayoutVersion();

		assertThat(maze.setWall(WALL, false)).isTrue();

		assertThat(maze.getScreenBlock(WALL).isNotAccessible()).isFalse();
		assertThat(maze.getScreenBlock(WALL).isBorderLeft()).isFalse();
		assertThat(maze.getScreenBlock(new Position(1, 1)).isBorderRight()).isFalse();
		assertThat(maze.getLayoutVersion()).isEqualTo(versionBefore + 1);
		assertThat(events).containsExactly(new MazeChangeEvent(WALL, false));
	}

	@Test
	void closingAnEmptyCellBuildsTheWallBorders() {
		assertThat(maze.setWall(TOP, true)).isTrue();

		assertThat(maze.getScreenBlock(TOP).isNotAccessible()).isTrue();
		assertThat(maze.getScreenBlock(TOP).isBorderLeft()).isTrue();
		assertThat(maze.getScreenBlock(new Position(1, 0)).isBorderRight()).isTrue();
		assertThat(events).containsExactly(new MazeChangeEvent(TOP, true));
	}

	@Test
	void closingIsRefusedWhenItWouldCutOffAPoint() {
		maze.setWall(TOP, true);
		var versionBefore = maze.getLayoutVersion();
		events.clear();

		assertThat(maze.setWall(BOTTOM, true)).isFalse();

		assertThat(maze.getScreenBlock(BOTTOM).isNotAccessible()).isFalse();
		assertThat(maze.getScreenBlock(BOTTOM).isBorderLeft()).isFalse();
		assertThat(maze.getLayoutVersion()).isEqualTo(versionBefore);
		assertThat(events).isEmpty();
	}

	@Test
	void closingIsRefusedOnAPointTheStartOrTheGhostReviver() {
		assertThat(maze.setWall(new Position(1, 0), true)).isFalse();
		assertThat(maze.setWall(new Position(0, 1), true)).isFalse();
		assertThat(maze.setWall(new Position(4, 1), true)).isFalse();
		assertThat(events).isEmpty();
	}

	@Test
	void aDoorCanCloseOnBonusPointsThatWereCutOffFromTheStart() {
		// zone fermée derrière la porte (2,2) : ses gommes sont inaccessibles porte fermée, c'est un bonus
		var level = new FileLevel(LevelParser.parse("test", """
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
		        """));
		var closedDoorMaze = new Maze(new ManageLevel(List.of(level)));
		closedDoorMaze.setLevelMap(1, false);
		var door = new Position(2, 2);

		assertThat(closedDoorMaze.setWall(door, false)).isTrue();
		assertThat(closedDoorMaze.setWall(door, true)).isTrue();
		assertThat(closedDoorMaze.getScreenBlock(door).isNotAccessible()).isTrue();
	}

	@Test
	void nothingChangesForAnUnknownCellOrTheSameState() {
		assertThat(maze.setWall(new Position(9, 9), true)).isFalse();
		assertThat(maze.setWall(WALL, true)).isFalse();
		assertThat(maze.setWall(TOP, false)).isFalse();
		assertThat(events).isEmpty();
	}
}
