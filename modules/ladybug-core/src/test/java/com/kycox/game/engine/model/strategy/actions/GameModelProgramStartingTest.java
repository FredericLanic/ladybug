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

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/** Le démarrage du programme : le menu vient tout de suite, sans attente. */
class GameModelProgramStartingTest {
	@Test
	@DisplayName("le démarrage passe à la présentation au battement suivant, sans attendre")
	void theMenuComesWithoutWaiting() {
		var status = mock(CurrentProgramStatus.class);
		var scheduler = mock(TickScheduler.class);
		var dependencies = new GameModelDependencies(status, mock(GameMessaging.class), mock(Score.class),
		        mock(GhostsGroup.class), mock(GroupMessages.class), mock(Ladybug.class), mock(LadybugsGroup.class),
		        mock(LadybugDying.class), mock(NewSounds.class), mock(Maze.class), mock(LevelState.class),
		        mock(Doors.class), mock(SuperPowerTimer.class), scheduler);
		var action = ArgumentCaptor.forClass(Runnable.class);

		new GameModelProgramStarting(dependencies).programBeat();

		verify(status).setProgramStarting();
		verify(scheduler).schedule(eq(0L), action.capture());
		verify(status, never()).setProgramPresentationStart();
		action.getValue().run();
		verify(status).setProgramPresentationStart();
	}
}
