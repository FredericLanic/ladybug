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

/** Une porte s'ouvre près d'un personnage à pouvoir et se referme après (étape 7 bis.1). */
class DoorControllerTest {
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
	private static final Position FAR = new Position(1, 1);
	private static final Position NEAR = new Position(1, 2);

	private Maze maze;
	private final Set<Position> occupied = new HashSet<>();
	private MazeChangeScheduler scheduler;
	private DoorController controller;

	@BeforeEach
	void setUp() {
		var level = new FileLevel(LevelParser.parse("test", LEVEL));
		maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, false);
		scheduler = new MazeChangeScheduler(maze, OccupancyRule.waitUntilFree(), occupied::contains, 500);
		controller = new DoorController(maze, scheduler, new ProximityTrigger(1), List.of(DOOR));
	}

	private void beat(long nowMs, Position... bearers) {
		controller.update(List.of(bearers), nowMs);
		scheduler.tick(nowMs);
	}

	private boolean isOpen() {
		return !maze.getScreenBlock(DOOR).isNotAccessible();
	}

	@Test
	void doorStaysClosedWhenTheBearerIsFarAway() {
		beat(0, FAR);
		assertThat(isOpen()).isFalse();
	}

	@Test
	void doorOpensWhenTheBearerComesCloseAndClosesWhenItLeaves() {
		beat(0, FAR);
		beat(100, NEAR);
		assertThat(isOpen()).isTrue();

		beat(200, FAR);
		assertThat(isOpen()).isFalse();
	}

	@Test
	void doorWithNobodyWithPowerStaysClosed() {
		beat(0);
		assertThat(isOpen()).isFalse();
	}

	@Test
	void doorDoesNotCloseOnACharacterStandingInIt() {
		beat(0, NEAR);
		occupied.add(DOOR);

		beat(100, FAR); // le porteur est parti, mais quelqu'un est dans la porte
		assertThat(isOpen()).isTrue();

		occupied.clear();
		beat(700, FAR);
		assertThat(isOpen()).isFalse();
	}

	@Test
	void postponedClosingIsCancelledWhenTheBearerComesBack() {
		beat(0, NEAR);
		occupied.add(DOOR);
		beat(100, FAR); // fermeture reportée
		assertThat(scheduler.hasPendingAt(DOOR)).isTrue();

		beat(200, NEAR); // le porteur revient
		assertThat(scheduler.hasPendingAt(DOOR)).isFalse();

		occupied.clear();
		beat(900, NEAR);
		assertThat(isOpen()).isTrue();
	}

	@Test
	void proximityTriggerUsesAManhattanRadius() {
		var trigger = new ProximityTrigger(2);

		assertThat(trigger.wantsOpen(DOOR, List.of(new Position(2, 4)))).isTrue();
		assertThat(trigger.wantsOpen(DOOR, List.of(new Position(3, 3)))).isTrue();
		assertThat(trigger.wantsOpen(DOOR, List.of(new Position(4, 3)))).isFalse();
		assertThat(trigger.wantsOpen(DOOR, List.of())).isFalse();
	}
}
