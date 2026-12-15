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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.GameModelManageAction;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * Le choix de l'état à chaque battement de la partie : mort, agonie ou jeu. Au
 * jeu, l'ordinateur reprend d'abord les fantômes humains sans vie (règle C50) et
 * rend à leur joueur ceux qui ont regagné une vie.
 */
class GameModelGameIsInGameTest {
	private final Ladybug ladybug = mock(Ladybug.class);
	private final GhostsGroup ghosts = mock(GhostsGroup.class);
	private final GameModelGameIsPlaying playing = mock(GameModelGameIsPlaying.class);
	private final GameModelLadybugIsDead dead = mock(GameModelLadybugIsDead.class);
	private final GameModelLadybugIsDying dying = mock(GameModelLadybugIsDying.class);
	private final GameModelManageAction manageAction = mock(GameModelManageAction.class);
	private GameModelGameIsInGame inGame;

	@BeforeEach
	void setUp() {
		var dependencies = new GameModelDependencies(mock(CurrentProgramStatus.class), mock(GameMessaging.class),
		        mock(Score.class), ghosts, mock(GroupMessages.class), ladybug, new LadybugsGroup(List.of(ladybug)),
		        mock(LadybugDying.class), mock(NewSounds.class), mock(Maze.class), mock(LevelState.class),
		        mock(Doors.class), mock(SuperPowerTimer.class), mock(TickScheduler.class));
		inGame = new GameModelGameIsInGame(dependencies, playing, dead, dying, manageAction);
	}

	@Test
	@DisplayName("en jeu, les fantômes humains sans vie sont repris et ceux qui ont regagné une vie sont rendus")
	void theComputerTakesOverAndReturnsGhostsWhileTheGameIsPlaying() {
		inGame.programBeat();

		verify(ghosts).releaseEliminatedHumanGhosts();
		verify(ghosts).returnRecoveredGhostsToTheirPlayers();
		verify(manageAction).changeStrategy(playing);
		verify(manageAction).execute();
	}

	@Test
	@DisplayName("pendant l'agonie de Ladybug, aucun fantôme n'est repris ni rendu")
	void nothingChangesForGhostsDuringTheAgony() {
		when(ladybug.getStatus()).thenReturn(LadybugStatus.DYING);

		inGame.programBeat();

		verify(manageAction).changeStrategy(dying);
		verify(ghosts, never()).releaseEliminatedHumanGhosts();
		verify(ghosts, never()).returnRecoveredGhostsToTheirPlayers();
	}

	@Test
	@DisplayName("à la mort de Ladybug, on passe à la scène de mort")
	void theDeathSceneFollowsTheDeath() {
		when(ladybug.getStatus()).thenReturn(LadybugStatus.DEAD);

		inGame.programBeat();

		verify(manageAction).changeStrategy(dead);
		verify(ghosts, never()).releaseEliminatedHumanGhosts();
	}
}
