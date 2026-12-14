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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.maths.DifficultyScale;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * Fin d'un niveau et victoire (idée I24 partie A) : un niveau réussi mène au
 * suivant, sauf le dernier, qui gagne la partie puis ramène à la présentation.
 */
class GameModelGameEndingsTest {
	private CurrentProgramStatus status;
	private TickScheduler scheduler;
	private GameModelDependencies dependencies;

	@BeforeEach
	void setUp() {
		status = mock(CurrentProgramStatus.class);
		scheduler = mock(TickScheduler.class);
		dependencies = new GameModelDependencies(status, mock(GameMessaging.class), mock(Score.class),
		        mock(GhostsGroup.class), mock(GroupMessages.class), mock(Ladybug.class), mock(LadybugsGroup.class), mock(LadybugDying.class),
		        mock(NewSounds.class), mock(Maze.class), mock(LevelState.class), mock(Doors.class),
		        mock(SuperPowerTimer.class), scheduler);
	}

	@Test
	@DisplayName("un niveau réussi avant le dernier est enregistré et mène au niveau suivant")
	void aLevelBeforeTheLastOneLeadsToTheNextLevel() {
		when(status.getNumLevel()).thenReturn(11);
		var ended = new GameModelLevelIsEnded(dependencies, new DifficultyScale(10, 12));
		ended.setEndingLevelMilliseconds(300);

		ended.programBeat();

		verify(status).setLevelEnding();
		verify(status).storeNumLevel();
		verify(scheduler).schedule(eq(300L), any());
		verify(status, never()).setGameWon();
	}

	@Test
	@DisplayName("le dernier niveau réussi gagne la partie et efface le niveau enregistré")
	void theLastLevelWinsTheGame() {
		when(status.getNumLevel()).thenReturn(12);

		new GameModelLevelIsEnded(dependencies, new DifficultyScale(10, 12)).programBeat();

		verify(status).initNumLevel();
		verify(status).setGameWon();
		verify(status, never()).setLevelEnding();
		verify(scheduler, never()).schedule(anyLong(), any());
	}

	@Test
	@DisplayName("la victoire affiche son écran, puis revient à la présentation")
	void aWonGameShowsItsScreenThenTheIntroduction() {
		new GameModelGameIsWon(dependencies).programBeat();

		verify(status).setGameWinning();
		var next = ArgumentCaptor.forClass(Runnable.class);
		verify(scheduler).schedule(eq(GameModelGameIsWon.WINNING_MILLISECONDS), next.capture());
		next.getValue().run();
		verify(status).setProgramPresentationStart();
	}
}
