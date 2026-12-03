package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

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
	private static final Position FAR = new Position(4, 4); // hors du labyrinthe : seule la distance compte
	private static final Position NEAR = new Position(1, 2);

	private Maze maze;

	/** Déclencheur « proche » à vol d'oiseau, en cases. */
	private ProximityTrigger trigger(double radius) {
		return new ProximityTrigger(radius);
	}

	private final Set<Position> occupied = new HashSet<>();
	private MazeChangeScheduler scheduler;
	private DoorController controller;

	@BeforeEach
	void setUp() {
		var level = new FileLevel(LevelParser.parse("test", LEVEL));
		maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, false);
		scheduler = new MazeChangeScheduler(maze, OccupancyRule.waitUntilFree(), occupied::contains, 500);
		controller = new DoorController(maze, scheduler, trigger(1.5), List.of(DOOR), 1);
	}

	private void beat(long nowMs, Position... bearers) {
		controller.update(Stream.of(bearers).map(Utils::convertBlockPointToGraphicPoint).toList(), nowMs);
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

	/** Une porte qui glisse en 4 battements : 0 → 0,25 → 0,5 → 0,75 → 1. */
	private DoorController slidingController() {
		return new DoorController(maze, scheduler, trigger(1.5), List.of(DOOR), 4);
	}

	@Test
	void slidingDoorBecomesPassableOnlyFromHalfWayWhenOpening() {
		controller = slidingController();

		beat(0, NEAR);
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.25);
		assertThat(isOpen()).isFalse();

		beat(40, NEAR);
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.5);
		assertThat(isOpen()).isTrue();

		beat(80, NEAR);
		beat(120, NEAR);
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(1.0);
	}

	@Test
	void slidingDoorBlocksThePassageAsSoonAsItIsLessThanHalfOpen() {
		controller = slidingController();
		for (var t = 0; t < 4; t++) {
			beat(t * 40, NEAR); // ouverte
		}

		beat(160, FAR);
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.75);
		assertThat(isOpen()).isTrue();

		beat(200, FAR);
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.5);
		assertThat(isOpen()).isTrue();

		beat(240, FAR);
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.25);
		assertThat(isOpen()).isFalse();
	}

	@Test
	void slidingDoorWaitsHalfOpenWhileACharacterIsInIt() {
		controller = slidingController();
		for (var t = 0; t < 4; t++) {
			beat(t * 40, NEAR); // ouverte
		}
		occupied.add(DOOR);

		for (var t = 4; t < 12; t++) {
			beat(t * 40, FAR);
		}
		assertThat(isOpen()).isTrue();
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.5);

		occupied.clear();
		for (var t = 12; t < 30; t++) { // le délai de retentative (500 ms) passe
			beat(t * 40, FAR);
		}
		assertThat(isOpen()).isFalse();
		assertThat(maze.getDoorOpenness(DOOR)).isEqualTo(0.0);
	}

	@Test
	void proximityIsMeasuredAsTheCrowFliesThroughWalls() {
		var door = new Position(1, 2);
		var trigger = new ProximityTrigger(ProximityTrigger.DEFAULT_RADIUS);

		assertThat(trigger.wantsOpen(door, pixels(1, 1))).isTrue(); // collée à la porte
		assertThat(trigger.wantsOpen(door, pixels(2, 3))).isTrue(); // en diagonale, 1,41 case
		assertThat(trigger.wantsOpen(door, pixels(3, 2))).isFalse(); // de l'autre côté d'un mur, 2 cases
		assertThat(trigger.wantsOpen(door, pixels(1, 4))).isFalse(); // 2 cases en ligne droite
		assertThat(trigger.wantsOpen(door, List.of())).isFalse();
	}

	@Test
	void proximityFollowsThePixelsBetweenTwoCells() {
		var door = new Position(1, 2);
		var trigger = new ProximityTrigger(ProximityTrigger.DEFAULT_RADIUS);
		var doorPixels = Utils.convertBlockPointToGraphicPoint(door);
		var block = GameMainConstants.BLOCK_SIZE;
		var inside = (int) (1.73 * block);
		var outside = (int) (1.77 * block) + 1;

		assertThat(trigger.wantsOpen(door, List.of(new Position(doorPixels.x() + inside, doorPixels.y())))).isTrue(); // 1,73 case
		assertThat(trigger.wantsOpen(door, List.of(new Position(doorPixels.x() + outside, doorPixels.y())))).isFalse(); // 1,77 case
	}

	@Test
	void doorBlinksBetweenOpeningAndApproachRadius() {
		var door = new Position(1, 2);
		var trigger = new ProximityTrigger(ProximityTrigger.DEFAULT_RADIUS);

		assertThat(trigger.isApproached(door, pixels(1, 1))).isTrue(); // 1 case : elle s'ouvre déjà
		assertThat(trigger.isApproached(door, pixels(1, 4))).isTrue(); // 2 cases : elle clignote
		assertThat(trigger.wantsOpen(door, pixels(1, 4))).isFalse(); // mais ne s'ouvre pas encore
		assertThat(trigger.isApproached(door, pixels(1, 5))).isFalse(); // 3 cases : discrète
		assertThat(trigger.isApproached(door, List.of())).isFalse();
	}

	@Test
	void controllerKeepsTheApproachedStateOfEachDoor() {
		beat(0, NEAR);
		assertThat(maze.isDoorApproached(DOOR)).isTrue();

		beat(100, FAR);
		assertThat(maze.isDoorApproached(DOOR)).isFalse();
	}

	private static List<Position> pixels(int x, int y) {
		return List.of(Utils.convertBlockPointToGraphicPoint(new Position(x, y)));
	}
}
