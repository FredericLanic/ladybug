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
package com.kycox.game.engine.model.strategy.actions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Border;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.maths.SpeedFunction;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * La règle d'équipe branchée sur les états du jeu, avec deux vrais Ladybug : sans
 * elle, seuls des « mocks » prouveraient le jeu à plusieurs.
 */
class TeamGameWiringTest {
	private static final Position START = new Position(GameMainConstants.BLOCK_SIZE, GameMainConstants.BLOCK_SIZE);

	private final CurrentProgramStatus status = mock(CurrentProgramStatus.class);
	private final GhostsGroup ghosts = mock(GhostsGroup.class);
	private final Maze maze = mock(Maze.class);
	private final LadybugDying dying = mock(LadybugDying.class);
	private final Ladybug first = new Ladybug();
	private final Ladybug second = new Ladybug();
	private GameModelDependencies dependencies;

	@BeforeEach
	void setUp() {
		var speed = mock(SpeedFunction.class);
		when(speed.getRealIndexSpeed(anyInt())).thenReturn(3);
		first.setSpeedFunction(speed);
		second.setSpeedFunction(speed);
		when(status.getNumLevel()).thenReturn(4);
		when(maze.getInitLadybugPos()).thenReturn(START);
		when(maze.getScreenBlock(any())).thenReturn(new ScreenBlock(0, EnumSet.noneOf(Border.class)));
		when(maze.getNbrBlocksWithPoint()).thenReturn(10);
		when(dying.getAgonyDuration()).thenReturn(1000L);
		dependencies = new GameModelDependencies(status, mock(GameMessaging.class), mock(Score.class), ghosts,
		        mock(GroupMessages.class), first, new LadybugsGroup(List.of(first, second)), dying,
		        mock(NewSounds.class), maze, mock(LevelState.class), mock(Doors.class), mock(SuperPowerTimer.class),
		        mock(TickScheduler.class));
	}

	@Test
	@DisplayName("au niveau suivant, un Ladybug en agonie perd quand même sa vie")
	void aDyingLadybugLosesItsLifeAtTheNextLevel() {
		first.setLeftLifes(1);
		second.setLeftLifes(2);
		first.startAgony(1000);
		second.startAgony(1000);

		new GameModelLevelIsStarting(dependencies, mock(Fruits.class)).programBeat();

		assertThat(first.isEliminated()).isTrue();
		assertThat(second.getLeftLifes()).isEqualTo(1);
		assertThat(second.getStatus()).isEqualTo(LadybugStatus.NORMAL);
		assertThat(second.getPosition()).isEqualTo(START);
	}

	@Test
	@DisplayName("un Ladybug attrapé agonise, l'autre continue et les fantômes ne sont pas remis au départ")
	void theGameGoesOnAroundACaughtLadybug() {
		var fruits = mock(Fruits.class);
		when(fruits.getActivationPercent()).thenReturn(100);
		first.setLeftLifes(3);
		second.setLeftLifes(3);
		first.setPosition(START);
		second.setPosition(START);
		second.setSpeedIndex(3);
		second.getPlayerInput().request(GameMainConstants.POINT_RIGHT);
		when(ghosts.eatLadybug()).thenReturn(true);
		doAnswer(call -> {
			first.beCaught();
			return null;
		}).when(ghosts).setActions(any(), any());

		new GameModelGameIsPlaying(dependencies, fruits).programBeat();

		assertThat(first.getStatus()).isEqualTo(LadybugStatus.DYING);
		assertThat(first.getPosition()).isEqualTo(START);
		assertThat(second.getStatus()).isEqualTo(LadybugStatus.NORMAL);
		assertThat(second.getPosition()).isNotEqualTo(START);
		verify(ghosts, never()).setStartLevel(anyInt(), any());
		verify(status, never()).setGameEnd();
	}
}
