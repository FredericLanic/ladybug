package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.tools.Position;

/** Application des changements de mur au bon moment (étape 7 bis.0). */
class MazeChangeSchedulerTest {
	/** Mur au centre (2,1) ; (2,0) et (2,2) sont des cases vides sans gomme. */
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
	private static final long RETRY = 500;

	private Maze maze;
	private final Set<Position> occupied = new HashSet<>();

	private MazeChangeScheduler scheduler(OccupancyRule rule) {
		return new MazeChangeScheduler(maze, rule, occupied::contains, RETRY);
	}

	@BeforeEach
	void setUp() {
		var level = new FileLevel(LevelParser.parse("test", LEVEL));
		maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, false);
	}

	@Test
	void changeIsAppliedOnlyOnceItsTimeHasCome() {
		var scheduler = scheduler(OccupancyRule.waitUntilFree());
		scheduler.schedule(new MazeChange(WALL, false, 1_000));

		assertThat(scheduler.tick(999)).isZero();
		assertThat(maze.getScreenBlock(WALL).isNotAccessible()).isTrue();

		assertThat(scheduler.tick(1_000)).isEqualTo(1);
		assertThat(maze.getScreenBlock(WALL).isNotAccessible()).isFalse();
		assertThat(scheduler.pendingCount()).isZero();
	}

	@Test
	void closingWaitsUntilTheCellIsFree() {
		var scheduler = scheduler(OccupancyRule.waitUntilFree());
		occupied.add(TOP);
		scheduler.schedule(new MazeChange(TOP, true, 0));

		assertThat(scheduler.tick(0)).isZero();
		assertThat(scheduler.pendingCount()).isEqualTo(1);
		assertThat(maze.getScreenBlock(TOP).isNotAccessible()).isFalse();

		assertThat(scheduler.tick(RETRY - 1)).isZero(); // pas encore l'heure de retenter
		occupied.clear();
		assertThat(scheduler.tick(RETRY)).isEqualTo(1);
		assertThat(maze.getScreenBlock(TOP).isNotAccessible()).isTrue();
		assertThat(scheduler.pendingCount()).isZero();
	}

	@Test
	void closingIsDroppedWhenTheRuleCancelsIt() {
		var scheduler = scheduler(OccupancyRule.cancelIfOccupied());
		occupied.add(TOP);
		scheduler.schedule(new MazeChange(TOP, true, 0));

		assertThat(scheduler.tick(0)).isZero();
		assertThat(scheduler.pendingCount()).isZero();
		assertThat(maze.getScreenBlock(TOP).isNotAccessible()).isFalse();
	}

	@Test
	void changeRefusedByTheMazeIsDropped() {
		var scheduler = scheduler(OccupancyRule.waitUntilFree());
		scheduler.schedule(new MazeChange(new Position(1, 0), true, 0)); // une gomme : refusé

		assertThat(scheduler.tick(0)).isZero();
		assertThat(scheduler.pendingCount()).isZero();
	}

	@Test
	void dueChangesAreAppliedOldestFirst() {
		var scheduler = scheduler(OccupancyRule.waitUntilFree());
		// ouvrir puis refermer le même mur, enregistrés dans le désordre
		scheduler.schedule(new MazeChange(WALL, true, 2_000));
		scheduler.schedule(new MazeChange(WALL, false, 1_000));

		assertThat(scheduler.tick(2_000)).isEqualTo(2);
		assertThat(maze.getScreenBlock(WALL).isNotAccessible()).isTrue();
	}
}
