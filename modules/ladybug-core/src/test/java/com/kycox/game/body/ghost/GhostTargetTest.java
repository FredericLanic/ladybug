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
package com.kycox.game.body.ghost;

import com.kycox.game.maze.LevelStructure;
import com.kycox.game.testutil.Ghosts;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.maze.Maze;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * Destination d'un fantôme ({@link Ghost#getTarget()}), affichée en mode debug :
 * la case visée quand il en vise une, rien quand il fuit ou est joué par un
 * humain. Elle ne change rien au déplacement (golden master identique).
 */
class GhostTargetTest {
	private LevelStructure level;
	private Maze maze;
	private Ladybug ladybug;
	private Position ladybugBlock;

	@BeforeEach
	void setUp() {
		level = LevelFixtures.level(1);
		maze = LevelFixtures.mazeOf(level);
		ladybugBlock = level.getInitLadybugBlockPos();
		ladybug = mock(Ladybug.class);
		when(ladybug.getPositionBlock()).thenReturn(ladybugBlock);
		when(ladybug.getPosition()).thenReturn(Utils.convertBlockPointToGraphicPoint(ladybugBlock));
		when(ladybug.isAllowedToDoActions()).thenReturn(true);
	}

	private Ghost ghostNextToLadybug(GhostStatus status) {
		var path = LevelFixtures.openNeighbours(ladybugBlock, maze);
		var ghost = Ghosts.named("Fizz");
		ghost.setPosition(Utils.convertBlockPointToGraphicPoint(path.get(0)));
		ghost.setStatus(status);
		ghost.setSpeedIndex(3);
		ghost.setMaximumAttackDist(Integer.MAX_VALUE);
		return ghost;
	}

	@Test
	@DisplayName("en attaque, le fantôme vise la case de Ladybug")
	void attackingGhostTargetsLadybug() {
		var ghost = ghostNextToLadybug(GhostStatus.NORMAL);
		ghost.moveComputedGhost(ladybug, maze);
		assertThat(ghost.getTarget()).isEqualTo(ladybugBlock);
	}

	@Test
	@DisplayName("un Ladybug qui clignote n'est pas poursuivi : le fantôme se promène")
	void aBlinkingLadybugIsNotChased() {
		var ghost = ghostNextToLadybug(GhostStatus.NORMAL);
		ghost.setSensitiveBehaviour(mock(com.kycox.game.tools.maths.GhostSensitiveBehaviour.class));
		when(ladybug.isProtected()).thenReturn(true);

		ghost.moveComputedGhost(ladybug, maze);

		assertThat(ghost.getTarget()).isNull();

		// le clignotement fini, la poursuite reprend
		when(ladybug.isProtected()).thenReturn(false);
		ghost.moveComputedGhost(ladybug, maze);
		assertThat(ghost.getTarget()).isEqualTo(ladybugBlock);
	}

	@Test
	@DisplayName("mangé, le fantôme vise le point de résurrection")
	void eatenGhostTargetsTheRevivalPoint() {
		var ghost = ghostNextToLadybug(GhostStatus.DYING);
		ghost.moveComputedGhost(ladybug, maze);
		assertThat(ghost.getTarget()).isEqualTo(level.getGhostRegenerateBlockPoint());
	}

	@Test
	@DisplayName("effrayé, le fantôme fuit : pas de destination")
	void scaredGhostHasNoTarget() {
		var ghost = ghostNextToLadybug(GhostStatus.NORMAL);
		ghost.moveComputedGhost(ladybug, maze);
		ghost.setStatus(GhostStatus.SCARED);
		ghost.moveComputedGhost(ladybug, maze);
		assertThat(ghost.getTarget()).isNull();
	}

	@Test
	@DisplayName("joué par un humain, le fantôme n'a pas de destination")
	void humanGhostHasNoTarget() {
		var ghost = ghostNextToLadybug(GhostStatus.NORMAL);
		ghost.moveComputedGhost(ladybug, maze);
		ghost.moveGhostUser(ladybug, maze, GameMainConstants.POINT_UP);
		assertThat(ghost.getTarget()).isNull();
	}
}
