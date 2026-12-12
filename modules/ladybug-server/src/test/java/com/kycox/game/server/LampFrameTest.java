package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.protocol.ServerMessage.RevealedWall;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/** En mode lampe, chacun ne reçoit que ce que sa lampe montre (étape W9a). */
class LampFrameTest {
	private static final int WIDTH = 30;
	private final MessageFactory factory = new MessageFactory(false);

	private static Position pixels(int column) {
		return new Position(column * GameMainConstants.BLOCK_SIZE, 0);
	}

	private static GhostSnapshot ghost(String name, int column, boolean computed) {
		return new GhostSnapshot(name, null, pixels(column), new Position(column, 0), pixels(0), null, computed, 1,
		        false, false, false, 2, null, 5, new Position(1, 1));
	}

	/** Un couloir plein de gommes, une porte et un message à chaque bout ; Ladybug à gauche. */
	private static GameSnapshot snapshot(boolean litLamp, Set<Position> hidden) {
		var cells = IntStream.range(0, WIDTH).mapToObj(x -> new CellSnapshot(new Position(x, 0), false, true, false,
		        true, false, true, false, false, false, GameMainConstants.NOFRUITID)).toList();
		var doors = List.of(new DoorSnapshot(new Position(1, 0), 0), new DoorSnapshot(new Position(20, 0), 0));
		var maze = new MazeSnapshot(1, WIDTH, 1, cells, doors, hidden, List.of(), false);
		var ladybug = new LadybugSnapshot("Ladybug", pixels(0), new Position(0, 0), new Position(1, 0), null, 3,
		        false, 1, true, false, 120L);
		var messages = List.of(new ScoreMessageSnapshot(pixels(1), "10", null, 0),
		        new ScoreMessageSnapshot(pixels(20), "200", null, 0));
		return new GameSnapshot(GameStatus.IN_GAME, 2, 150, 1, ladybug,
		        List.of(ghost("Blinky", 20, false), ghost("Pinky", 2, true)), maze, litLamp,
		        LevelRendering.LINES_RENDERING, messages, List.of(), null);
	}

	private static GameSnapshot lamps() {
		return snapshot(true, Set.of());
	}

	private static List<String> names(Frame frame) {
		return frame.ghosts().stream().map(GhostSnapshot::name).toList();
	}

	@Test
	void theVeilDependsOnTheLampMode() {
		assertThat(factory.isVeiled(lamps())).isTrue();
		assertThat(factory.isVeiled(snapshot(false, Set.of()))).isFalse();
		assertThat(factory.frame(snapshot(false, Set.of()), "Ladybug").lamps()).isEmpty();
	}

	@Test
	void ladybugReceivesOnlyWhatHerLampShows() {
		var frame = factory.frame(lamps(), "Ladybug");

		assertThat(frame.lamps()).containsExactly(pixels(0));
		assertThat(frame.ladybugVisible()).isTrue();
		assertThat(names(frame)).containsExactly("Pinky");
		assertThat(frame.contents()).extracting(content -> content.coordinate().x()).containsExactly(0, 1, 2, 3, 4);
		assertThat(frame.doors()).extracting(DoorSnapshot::cell).containsExactly(new Position(1, 0));
		assertThat(frame.scoreMessages()).extracting(ScoreMessageSnapshot::value).containsExactly("10");
		assertThat(frame.ghosts()).allSatisfy(ghost -> {
			assertThat(ghost.target()).isNull();
			assertThat(ghost.moveStyle()).isNull();
			assertThat(ghost.maximumAttackDist()).isZero();
		});
	}

	@Test
	void aHumanGhostNeverLearnsWhereADistantLadybugIs() {
		var frame = factory.frame(lamps(), "Blinky");

		assertThat(frame.lamps()).containsExactly(pixels(20));
		assertThat(frame.ladybugVisible()).isFalse();
		assertThat(frame.ladybug().position()).isEqualTo(new Position(0, 0));
		assertThat(frame.ladybug().block()).isEqualTo(new Position(0, 0));
		assertThat(frame.ladybug().leftLifes()).isEqualTo(3);
		assertThat(names(frame)).containsExactly("Blinky");
		assertThat(frame.contents()).extracting(CellContent::coordinate).contains(new Position(20, 0))
		        .doesNotContain(new Position(0, 0));
	}

	@Test
	void aSpectatorOrAnEliminatedGhostReceivesEverything() {
		var spectator = factory.frame(lamps(), null);

		assertThat(spectator.lamps()).containsExactly(pixels(0), pixels(20));
		assertThat(spectator.ladybugVisible()).isTrue();
		assertThat(names(spectator)).containsExactly("Blinky", "Pinky");
		assertThat(spectator.contents()).hasSize(WIDTH);
		assertThat(spectator.ghosts()).allSatisfy(ghost -> assertThat(ghost.target()).isNotNull());
		assertThat(factory.frame(lamps(), "Pinky")).isEqualTo(spectator);
		assertThat(factory.frame(lamps(), "Inconnu")).isEqualTo(spectator);
	}

	@Test
	void aZoneRevealedFarAwayStaysSecret() {
		var hidden = IntStream.range(19, WIDTH).mapToObj(x -> new Position(x, 0))
		        .collect(java.util.stream.Collectors.toSet());
		var snapshot = snapshot(true, hidden);

		assertThat(factory.frame(snapshot, null).revealedCells()).isNotEmpty();
		assertThat(factory.frame(snapshot, null).revealedWalls()).isNotEmpty();
		var ladybug = factory.frame(snapshot, "Ladybug");
		assertThat(ladybug.revealedCells()).isEmpty();
		assertThat(ladybug.revealedWalls()).extracting(RevealedWall::coordinate).isEmpty();
		assertThat(factory.frame(snapshot, "Blinky").revealedCells()).isNotEmpty();
	}

	@Test
	void theDebugServerKeepsTheGhostSecrets() {
		var frame = new MessageFactory(true).frame(lamps(), "Ladybug");

		assertThat(frame.ghosts()).allSatisfy(ghost -> assertThat(ghost.target()).isNotNull());
	}
}
