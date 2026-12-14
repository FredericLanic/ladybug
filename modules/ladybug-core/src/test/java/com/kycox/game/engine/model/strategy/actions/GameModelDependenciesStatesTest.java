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

import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
import com.kycox.game.maze.repo.LevelRepository;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * Les états du jeu reçoivent leurs collaborateurs par {@link GameModelDependencies}
 * (étape 8.5c-4) : on vérifie que chacun les trouve, et le comportement des deux états
 * les plus simples (fantôme mort, reprise de l'ancien niveau).
 */
class GameModelDependenciesStatesTest {
	private CurrentProgramStatus status;
	private Ladybug ladybug;
	private GhostsGroup ghosts;
	private LadybugsGroup ladybugs;
	private Maze maze;
	private GameModelDependencies dependencies;

	@BeforeEach
	void setUp() {
		status = mock(CurrentProgramStatus.class);
		ladybug = mock(Ladybug.class);
		ghosts = mock(GhostsGroup.class);
		ladybugs = new LadybugsGroup(List.of(ladybug));
		maze = mock(Maze.class);
		dependencies = new GameModelDependencies(status, mock(GameMessaging.class), mock(Score.class), ghosts,
		        mock(GroupMessages.class), ladybug, ladybugs, mock(LadybugDying.class), mock(NewSounds.class), maze,
		        mock(LevelState.class), mock(Doors.class), mock(SuperPowerTimer.class), mock(TickScheduler.class));
	}

	@Test
	@DisplayName("un état du jeu retrouve chaque objet partagé reçu dans ses dépendances")
	void aStateFindsEverySharedObject() {
		var state = new GameModelGhostIsDead(dependencies);

		assertThat(state.getCurrentGameStatus()).isSameAs(dependencies.currentGameStatus());
		assertThat(state.getGameScore()).isSameAs(dependencies.gameScore());
		assertThat(state.getGroupGhosts()).isSameAs(dependencies.groupGhosts());
		assertThat(state.getGroupMessages()).isSameAs(dependencies.groupMessages());
		assertThat(state.getLadybug()).isSameAs(dependencies.ladybug());
		assertThat(state.getLadybugDying()).isSameAs(dependencies.ladybugDying());
		assertThat(state.getNewSounds()).isSameAs(dependencies.newSounds());
		assertThat(state.getMaze()).isSameAs(dependencies.maze());
		assertThat(state.getLevelState()).isSameAs(dependencies.levelState());
	}

	@Test
	@DisplayName("quand un fantôme est mort, la partie se termine")
	void aDeadGhostEndsTheGame() {
		new GameModelGhostIsDead(dependencies).programBeat();

		verify(status).setGameEnd();
	}

	@Test
	@DisplayName("sans niveau sauvegardé, on lance directement une nouvelle partie")
	void withoutASavedLevelANewGameStarts() {
		var repository = mock(LevelRepository.class);
		when(repository.getNumLevel()).thenReturn(0);

		new GameModelAskKeepPreviousGameLevel(dependencies, repository).programBeat();

		verify(status).setGameStart();
		verify(ladybug, never()).move(maze);
	}

	@Test
	@DisplayName("avec un niveau sauvegardé, les personnages bougent en attendant la réponse du joueur")
	void withASavedLevelTheBodiesMoveWhileWaiting() {
		var repository = mock(LevelRepository.class);
		when(repository.getNumLevel()).thenReturn(4);

		new GameModelAskKeepPreviousGameLevel(dependencies, repository).programBeat();

		verify(ladybug).setActions(maze);
		verify(ghosts).setActions(ladybugs, maze);
		verify(ladybug).move(maze);
		verify(ghosts).moveWithoutPlayerRequests(ladybugs, maze);
		verify(status, never()).setGameStart();
	}
}
