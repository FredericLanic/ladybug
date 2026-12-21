/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game.client;

import static com.kycox.game.client.Messages.frame;
import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.CellShape;
import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.protocol.ServerMessage.GhostLives;
import com.kycox.game.protocol.ServerMessage.Layout;
import com.kycox.game.protocol.ServerMessage.RevealedWall;
import com.kycox.game.protocol.ServerMessage.TeamMember;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.LivesSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;

class SnapshotAssemblerTest {

	private static final CellShape OPEN = new CellShape(false, true, false, true, false, false, false);
	private static final Position FIRST = new Position(0, 0);
	private static final Position BELOW = new Position(0, 1);

	private final SnapshotAssembler assembler = new SnapshotAssembler();

	/** Un labyrinthe de 2 cases sur 2. */
	private static Layout layout(int version) {
		return new Layout(version, 2, 2, null, List.of(OPEN, OPEN, OPEN, OPEN), List.of());
	}

	private static Frame frameWith(List<CellContent> contents, List<CellSnapshot> cells, List<RevealedWall> walls) {
		return new Frame(2, GameStatus.IN_GAME, 3, 500, 2, List.of(), List.of(), List.of(), List.of(), true,
		        List.of(FIRST), contents, List.of(), cells, walls, List.of(), List.of());
	}

	@Test
	void nothingWithoutTheLayoutOfTheFrame() {
		assertThat(assembler.snapshot(frame(100, List.of()), null)).isEmpty();

		assembler.layout(layout(7));

		assertThat(assembler.snapshot(frame(100, List.of()), null)).isEmpty();
	}

	@Test
	void theCellsAreRebuiltFromShapesAndContents() {
		assembler.layout(layout(2));

		var photo = assembler
		        .snapshot(frameWith(List.of(new CellContent(BELOW, true, false, 4)), List.of(), List.of()), "Ladybug")
		        .orElseThrow();

		assertThat(photo.score()).isEqualTo(500);
		assertThat(photo.numLevel()).isEqualTo(3);
		assertThat(photo.viewpoint().own()).contains("Ladybug");
		assertThat(photo.viewpoint().lamps()).containsExactly(FIRST);
		assertThat(photo.maze().cells()).extracting(CellSnapshot::coordinate).containsExactly(FIRST, new Position(1, 0),
		        BELOW, new Position(1, 1));
		assertThat(photo.maze().cellAt(BELOW)).isEqualTo(new CellSnapshot(BELOW, false, true, false, true, false,
		        true, false, false, false, 4));
		assertThat(photo.maze().cellAt(FIRST).idRefFruit()).isEqualTo(GameMainConstants.NOFRUITID);
		assertThat(photo.maze().hiddenCells()).isEmpty();
	}

	@Test
	void everyFieldOfTheFrameReachesThePhoto() {
		assembler.layout(new Layout(2, 2, 2, LevelRendering.LINES_RENDERING, List.of(OPEN, OPEN, OPEN, OPEN),
		        List.of()));
		var doors = List.of(new DoorSnapshot(FIRST, 0));
		var messages = List.of(new ScoreMessageSnapshot(FIRST, "10", null, 0));
		var sounds = List.of(Sounds.values()[0]);
		var message = new Frame(2, GameStatus.LEVEL_STARTING, 3, 500, 4, List.of(), List.of(), List.of(), List.of(),
		        true, List.of(), List.of(), doors, List.of(), List.of(), messages, sounds);

		var photo = assembler.snapshot(message, null).orElseThrow();

		assertThat(photo.status()).isEqualTo(GameStatus.LEVEL_STARTING);
		assertThat(photo.nbrPlayers()).isEqualTo(4);
		assertThat(photo.litLampMode()).isTrue();
		assertThat(photo.levelRendering()).isEqualTo(LevelRendering.LINES_RENDERING);
		assertThat(photo.maze().doors()).isEqualTo(doors);
		assertThat(photo.scoreMessages()).isEqualTo(messages);
		assertThat(photo.sounds()).isEqualTo(sounds);
		assertThat(photo.allowsFirstPersonView()).isFalse();
	}

	@Test
	void aSpectatorNeverGetsTheFirstPersonViewOfTheLonePlayer() {
		assembler.layout(layout(2));
		var team = List.of(new TeamMember("Ladybug", LadybugColor.BLUE, LadybugStatus.NORMAL, 2, false, true));
		var position = new Position(0, 0);
		var ladybug = new LadybugSnapshot("Ladybug", LadybugColor.BLUE, position, position, position,
		        LadybugStatus.NORMAL, 2, false, 0, false, false, 0, false, true);
		var message = new Frame(2, GameStatus.IN_GAME, 1, 0, 1, List.of(ladybug), team, List.of(), List.of(), false,
		        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());

		assertThat(assembler.snapshot(message, null).orElseThrow().allowsFirstPersonView()).isFalse();
		assertThat(assembler.snapshot(message, "Ladybug").orElseThrow().allowsFirstPersonView()).isTrue();
	}

	@Test
	void revealedCellsAndWallsReplaceWhatTheLayoutShows() {
		assembler.layout(layout(2));
		var revealed = new CellSnapshot(FIRST, true, true, true, true, false, true, false, false, false, -1);
		var wall = new RevealedWall(BELOW, true, false, true, false, true);

		var maze = assembler
		        .snapshot(frameWith(List.of(new CellContent(BELOW, false, true, -1)), List.of(revealed), List.of(wall)),
		                null)
		        .orElseThrow().maze();

		assertThat(maze.cellAt(FIRST)).isEqualTo(revealed);
		assertThat(maze.cellAt(BELOW)).isEqualTo(new CellSnapshot(BELOW, true, false, true, false, true, false, true,
		        false, false, -1));
	}

	@Test
	void theMazeNumberChangesOnlyWithTheShownWalls() {
		assembler.layout(layout(2));
		var plain = frameWith(List.of(), List.of(), List.of());
		var eaten = frameWith(List.of(new CellContent(FIRST, true, false, -1)), List.of(), List.of());
		var opened = frameWith(List.of(), List.of(), List.of(new RevealedWall(FIRST, false, false, false, false,
		        false)));

		var first = version(plain);

		assertThat(first).isLessThan(-1);
		assertThat(version(eaten)).isEqualTo(first);
		var changed = version(opened);
		assertThat(changed).isLessThan(first);
		assembler.layout(layout(2));
		assertThat(version(opened)).isLessThan(changed);
	}

	private int version(Frame frame) {
		return assembler.snapshot(frame, null).orElseThrow().maze().layoutVersion();
	}

	@Test
	void theLivesComeFromTheTeamAndTheGhosts() {
		assembler.layout(layout(2));
		var team = List.of(new TeamMember("Ladybug", LadybugColor.BLUE, LadybugStatus.NORMAL, 2, false, true),
		        new TeamMember("Pickle", LadybugColor.RED, LadybugStatus.NORMAL, 3, false, false));
		var message = new Frame(2, GameStatus.IN_GAME, 1, 0, 2, List.of(), team,
		        List.of(new GhostLives("Krok", GhostColor.RED, 1)), List.of(), false, List.of(), List.of(), List.of(),
		        List.of(), List.of(), List.of(), List.of());

		assertThat(assembler.snapshot(message, null).orElseThrow().lives()).containsExactly(
		        new LivesSnapshot.OfLadybug("Ladybug", LadybugColor.BLUE, 2),
		        new LivesSnapshot.OfGhost("Krok", GhostColor.RED, 1));
	}
}
