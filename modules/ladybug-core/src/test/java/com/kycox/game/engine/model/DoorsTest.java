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
package com.kycox.game.engine.model;

import com.kycox.game.body.LadybugsGroup;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.Body;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.maze.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.maze.ManageLevel;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;
import com.kycox.game.tools.maths.DoorPowerPolicy;

/** Les portes branchées sur Ladybug, les fantômes et le numéro du niveau (étape 7 bis.1). */
class DoorsTest {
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
	private static final Position FAR = new Position(1, 0);
	private static final Position NEAR = new Position(1, 2);

	private Maze maze;
	private Ladybug ladybug;
	private Ghost ghost;
	private CurrentProgramStatus status;
	private Doors doors;

	@BeforeEach
	void setUp() {
		maze = new Maze(new ManageLevel(List.of(new FileLevel(LevelParser.parse("test", LEVEL)))));
		maze.setLevelMap(1, false);
		ladybug = mock(Ladybug.class);
		place(ladybug, FAR);
		ghost = mock(Ghost.class);
		when(ghost.getName()).thenReturn("Krok");
		place(ghost, new Position(3, 3));
		var group = mock(GhostsGroup.class);
		when(group.getGhosts()).thenReturn(List.of(ghost));
		status = mock(CurrentProgramStatus.class);
		doors = new Doors(maze, new LadybugsGroup(List.of(ladybug)), group, status, Optional.of(DoorPowerPolicy.DEFAULT));
		doors.startLevel();
	}

	/** Pose un personnage pile sur une case : sa position en cases et en pixels sont cohérentes. */
	private static void place(Body body, Position block) {
		when(body.getPositionBlock()).thenReturn(block);
		when(body.getPosition()).thenReturn(Utils.convertBlockPointToGraphicPoint(block));
	}

	private boolean isOpen() {
		return !maze.getScreenBlock(DOOR).isNotAccessible();
	}

	/** La porte glisse sur 10 battements : on en joue assez pour qu'elle ait fini. */
	private void beats(int count) {
		for (var i = 0; i < count; i++) {
			doors.beat();
		}
	}

	@Test
	void doorStaysClosedBeforeLadybugHasThePower() {
		when(status.getNumLevel()).thenReturn(3);
		place(ladybug, NEAR);

		beats(12);

		assertThat(isOpen()).isFalse();
	}

	@Test
	void doorOpensNearLadybugAndClosesAfterShesGone() {
		when(status.getNumLevel()).thenReturn(5);
		place(ladybug, NEAR);
		beats(12);
		assertThat(isOpen()).isTrue();

		place(ladybug, FAR);
		beats(12);
		assertThat(isOpen()).isFalse();
	}

	@Test
	void ghostNearTheDoorDoesNotOpenItWithoutThePower() {
		when(status.getNumLevel()).thenReturn(5);
		place(ghost, NEAR);

		beats(12);

		assertThat(isOpen()).isFalse();
	}

	@Test
	void aGhostWithThePowerOpensTheDoor() {
		when(status.getNumLevel()).thenReturn(9); // un seul fantôme dans le jeu : c'est lui qui a le pouvoir
		place(ghost, NEAR);

		beats(12);

		assertThat(isOpen()).isTrue();
	}

	@Test
	void doorDoesNotCloseOnACharacterStandingInIt() {
		when(status.getNumLevel()).thenReturn(5);
		place(ladybug, NEAR);
		beats(12);
		assertThat(isOpen()).isTrue();

		place(ladybug, DOOR); // Ladybug est dans la porte, puis s'en éloigne d'une case
		place(ghost, DOOR);
		beats(12);
		assertThat(isOpen()).isTrue();
	}

	@Test
	void doorDoesNotCloseOnACharacterHalfWayIntoIt() {
		when(status.getNumLevel()).thenReturn(5);
		place(ladybug, NEAR);
		beats(12);
		assertThat(isOpen()).isTrue();

		place(ladybug, FAR);
		// le fantôme entre dans la porte : encore compté sur la case voisine, mais déjà à cheval sur la porte
		var doorPixels = Utils.convertBlockPointToGraphicPoint(DOOR);
		when(ghost.getPositionBlock()).thenReturn(NEAR);
		when(ghost.getPosition()).thenReturn(new Position(doorPixels.x() - 20, doorPixels.y()));
		beats(12);
		assertThat(isOpen()).as("la porte attend : le fantôme y est à moitié").isTrue();

		place(ghost, new Position(3, 3)); // il s'éloigne
		beats(12);
		assertThat(isOpen()).isFalse();
	}

	@Test
	void startLevelClosesTheDoorsAgain() {
		when(status.getNumLevel()).thenReturn(5);
		place(ladybug, NEAR);
		beats(12);

		maze.setLevelMap(1, false);
		doors.startLevel();

		assertThat(isOpen()).isFalse();
	}

	@Test
	@DisplayName("n'importe quel Ladybug encore en jeu ouvre la porte, pas un éliminé")
	void anyLadybugStillInPlayOpensTheDoor() {
		when(status.getNumLevel()).thenReturn(5);
		var second = mock(Ladybug.class);
		place(second, NEAR);
		when(second.isEliminated()).thenReturn(true);
		var group = mock(GhostsGroup.class);
		when(group.getGhosts()).thenReturn(List.of(ghost));
		doors = new Doors(maze, new LadybugsGroup(List.of(ladybug, second)), group, status,
		        Optional.of(DoorPowerPolicy.DEFAULT));
		doors.startLevel();

		beats(12);
		assertThat(isOpen()).isFalse();

		when(second.isEliminated()).thenReturn(false);
		beats(12);
		assertThat(isOpen()).isTrue();
	}
}
