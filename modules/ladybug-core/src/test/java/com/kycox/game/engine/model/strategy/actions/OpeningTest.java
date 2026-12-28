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
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.snapshot.OpeningStep;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/** Le départ d'une partie : le niveau, « prêt », 3, 2, 1, puis les personnages partent. */
class OpeningTest {
	private static final long BEATS_PER_STEP = OpeningStep.STEP_MILLISECONDS / GameMainConstants.PACE;

	private final CurrentProgramStatus status = mock(CurrentProgramStatus.class);
	private final LevelState levelState = new LevelState();
	private final TickScheduler scheduler = new TickScheduler();
	private final Ladybug ladybug = mock(Ladybug.class);
	private final GameModelLevelIsStarting state = new GameModelLevelIsStarting(
	        new GameModelDependencies(status, mock(GameMessaging.class), mock(Score.class), mock(GhostsGroup.class),
	                mock(GroupMessages.class), ladybug, new LadybugsGroup(List.of(ladybug)), mock(LadybugDying.class),
	                mock(NewSounds.class), mock(Maze.class, RETURNS_DEEP_STUBS), levelState, mock(Doors.class),
	                mock(SuperPowerTimer.class), scheduler),
	        mock(Fruits.class));

	private void beats(long number) {
		for (var beat = 0; beat < number; beat++) {
			scheduler.tick();
		}
	}

	@Test
	@DisplayName("au départ, chaque étape dure une seconde et la partie commence après la dernière")
	void everyStepLastsOneSecond() {
		levelState.requestOpening();

		state.programBeat();

		for (var step : List.of(OpeningStep.LEVEL, OpeningStep.READY, OpeningStep.THREE, OpeningStep.TWO,
		        OpeningStep.ONE)) {
			assertThat(levelState.getOpeningStep()).isEqualTo(step);
			verify(status, never()).setInGame();
			beats(BEATS_PER_STEP);
		}
		assertThat(levelState.getOpeningStep()).isEqualTo(OpeningStep.NONE);
		verify(status).setInGame();
	}

	@Test
	@DisplayName("aux niveaux suivants, il n'y a plus d'étapes de départ")
	void laterLevelsHaveNoOpening() {
		levelState.requestOpening();
		state.programBeat();

		state.programBeat();

		assertThat(levelState.getOpeningStep()).isEqualTo(OpeningStep.NONE);
	}
}
