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
package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.RevealedWall;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Les messages envoyés au navigateur (étape W2b), sur un couloir de 20 cases dont
 * la seconde moitié est une zone cachée.
 */
class MessageFactoryTest {
	private static final int WIDTH = 20;
	private static final Set<Position> HIDDEN = IntStream.range(10, WIDTH).mapToObj(x -> new Position(x, 0))
	        .collect(Collectors.toSet());

	private final MessageFactory factory = new MessageFactory(false);

	/** Une gomme et un téléporteur partout ; déguisé, le côté caché est un mur. */
	private static MazeSnapshot corridor(List<DoorSnapshot> doors) {
		var cells = IntStream.range(0, WIDTH).mapToObj(x -> cell(x, false, true)).toList();
		var disguised = IntStream.range(0, WIDTH).mapToObj(x -> cell(x, x >= 10, false)).toList();
		return new MazeSnapshot(3, WIDTH, 1, cells, doors, HIDDEN, disguised, false);
	}

	private static CellSnapshot cell(int x, boolean wall, boolean filled) {
		return new CellSnapshot(new Position(x, 0), false, true, false, true, wall, filled, false, filled, filled,
		        GameMainConstants.NOFRUITID);
	}

	private static GameSnapshot snapshot(MazeSnapshot maze, int ladybugColumn, int... ghostColumns) {
		var ladybug = mock(LadybugSnapshot.class);
		when(ladybug.position()).thenReturn(pixels(ladybugColumn));
		var ghosts = IntStream.of(ghostColumns).mapToObj(column -> {
			var ghost = mock(GhostSnapshot.class);
			when(ghost.computed()).thenReturn(true);
			when(ghost.position()).thenReturn(pixels(column));
			return ghost;
		}).toList();
		return new GameSnapshot(GameStatus.IN_GAME, 2, 150, 1, ladybug, ghosts, maze, false,
		        LevelRendering.LINES_RENDERING, List.of(), List.of());
	}

	private static Position pixels(int column) {
		return new Position(column * GameMainConstants.BLOCK_SIZE, 0);
	}

	@Test
	void theLayoutShowsTheDisguisedMazeAndNoSecretDecoration() {
		var layout = factory.layout(snapshot(corridor(List.of()), 0));

		assertThat(layout.layoutVersion()).isEqualTo(3);
		assertThat(layout.cells()).hasSize(WIDTH);
		assertThat(layout.cells().get(0).teleportation()).isTrue();
		assertThat(layout.cells().get(0).ghostReviver()).isTrue();
		assertThat(layout.cells().get(15).notAccessible()).isTrue();
		assertThat(layout.cells().get(15).teleportation()).isFalse();
		assertThat(layout.cells().get(15).ghostReviver()).isFalse();
	}

	@Test
	void theHiddenCellsLeaveOnlyWhenTheServerAllowsDebug() {
		var snapshot = snapshot(corridor(List.of()), 0);

		assertThat(factory.layout(snapshot).debugHiddenCells()).isEmpty();
		assertThat(new MessageFactory(true).layout(snapshot).debugHiddenCells())
		        .containsExactlyElementsOf(HIDDEN.stream().sorted(Comparator.comparingInt(Position::x)).toList());
	}

	@Test
	void aMazeWithoutHiddenZoneIsSentAsItIs() {
		var maze = new MazeSnapshot(1, 1, 1, List.of(cell(0, false, true)));

		var layout = factory.layout(snapshot(maze, 0));

		assertThat(layout.cells()).singleElement().satisfies(shape -> assertThat(shape.teleportation()).isTrue());
	}

	@Test
	void nothingHiddenLeavesWhileNobodyLooks() {
		var frame = factory.frame(snapshot(corridor(List.of()), 0, 5, 19));

		assertThat(frame.contents()).hasSize(10).extracting(CellContent::coordinate).doesNotContainAnyElementsOf(HIDDEN);
		assertThat(frame.revealedCells()).isEmpty();
		assertThat(frame.revealedWalls()).isEmpty();
		assertThat(frame.ghosts()).singleElement()
		        .satisfies(ghost -> assertThat(ghost.position()).isEqualTo(pixels(5)));
	}

	@Test
	void lookingIntoTheZoneRevealsOnlyTheNearbyCells() {
		var frame = factory.frame(snapshot(corridor(List.of()), 10, 11, 19));

		assertThat(frame.revealedCells()).extracting(CellSnapshot::coordinate).contains(new Position(10, 0))
		        .doesNotContain(new Position(19, 0));
		assertThat(frame.revealedCells()).allMatch(CellSnapshot::point);
		assertThat(frame.ghosts()).singleElement()
		        .satisfies(ghost -> assertThat(ghost.position()).isEqualTo(pixels(11)));
	}

	@Test
	void theRealShapeOfTheCellsAroundARevealedZoneLeavesWithIt() {
		var frame = factory.frame(snapshot(corridor(List.of()), 10, 11, 19));

		// la case 9 touche la zone : sa vraie forme, et rien de la zone elle-même
		assertThat(frame.revealedWalls())
		        .containsExactly(new RevealedWall(new Position(9, 0), false, true, false, true, false));
	}

	@Test
	void anOpenDoorIntoTheZoneShowsItsShapeEvenWhenNobodyIsInside() {
		var open = new DoorSnapshot(new Position(9, 0), 1);
		var far = new DoorSnapshot(new Position(2, 0), 1);

		var frame = factory.frame(snapshot(corridor(List.of(open, far)), 0));

		assertThat(frame.revealedWalls()).extracting(RevealedWall::coordinate).containsExactly(new Position(9, 0));
	}

	@Test
	void aDoorBuriedInTheZoneIsNotSent() {
		var open = new DoorSnapshot(new Position(0, 1), 0);
		var entrance = new DoorSnapshot(new Position(1, 1), 0);
		var buried = new DoorSnapshot(new Position(3, 1), 0);
		// un bloc de 5 sur 3 dont les colonnes 2 à 4 sont cachées sur les trois lignes
		var cells = IntStream.range(0, 15).mapToObj(i -> new CellSnapshot(new Position(i % 5, i / 5), false, false,
		        false, false, false, false, false, false, false, GameMainConstants.NOFRUITID)).toList();
		var hidden = cells.stream().map(CellSnapshot::coordinate).filter(c -> c.x() >= 2).collect(Collectors.toSet());
		var maze = new MazeSnapshot(1, 5, 3, cells, List.of(open, entrance, buried), hidden);

		var frame = factory.frame(snapshot(maze, 0));

		assertThat(frame.doors()).containsExactly(open, entrance);
	}

	@Test
	void emptyCellsAreLeftOutAndFruitsKept() {
		var empty = cell(0, false, false);
		var fruit = new CellSnapshot(new Position(1, 0), false, false, false, false, false, false, false, false, false,
		        GameMainConstants.NOFRUITID + 1);
		var mega = new CellSnapshot(new Position(2, 0), false, false, false, false, false, false, true, false, false,
		        GameMainConstants.NOFRUITID);
		var maze = new MazeSnapshot(1, 3, 1, List.of(empty, fruit, mega));

		var frame = factory.frame(snapshot(maze, 0));

		assertThat(frame.contents()).extracting(CellContent::coordinate).containsExactly(new Position(1, 0),
		        new Position(2, 0));
		assertThat(frame.score()).isEqualTo(150);
		assertThat(frame.status()).isEqualTo(GameStatus.IN_GAME);
	}
}
