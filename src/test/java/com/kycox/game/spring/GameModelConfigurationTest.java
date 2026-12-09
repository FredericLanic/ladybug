package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.maths.DifficultyScale;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * Spring assemble le modèle : le regroupement des objets partagés, l'état du niveau
 * avec son échelle de difficulté, et le salon.
 */
class GameModelConfigurationTest {
	private final GameModelConfiguration configuration = new GameModelConfiguration();

	@Test
	@DisplayName("le regroupement contient chaque objet reçu, à sa place")
	void theDependenciesHoldEveryObject() {
		var status = mock(CurrentProgramStatus.class);
		var messaging = mock(GameMessaging.class);
		var score = mock(Score.class);
		var ghosts = mock(GhostsGroup.class);
		var messages = mock(GroupMessages.class);
		var ladybug = mock(Ladybug.class);
		var dying = mock(LadybugDying.class);
		var sounds = mock(NewSounds.class);
		var maze = mock(Maze.class);
		var levelState = mock(LevelState.class);
		var doors = mock(Doors.class);
		var superPower = mock(SuperPowerTimer.class);
		var ticks = mock(TickScheduler.class);

		var dependencies = configuration.gameModelDependencies(status, messaging, score, ghosts, messages, ladybug,
		        dying, sounds, maze, levelState, doors, superPower, ticks);

		assertThat(dependencies.currentGameStatus()).isSameAs(status);
		assertThat(dependencies.gameMessaging()).isSameAs(messaging);
		assertThat(dependencies.gameScore()).isSameAs(score);
		assertThat(dependencies.groupGhosts()).isSameAs(ghosts);
		assertThat(dependencies.groupMessages()).isSameAs(messages);
		assertThat(dependencies.ladybug()).isSameAs(ladybug);
		assertThat(dependencies.ladybugDying()).isSameAs(dying);
		assertThat(dependencies.newSounds()).isSameAs(sounds);
		assertThat(dependencies.maze()).isSameAs(maze);
		assertThat(dependencies.levelState()).isSameAs(levelState);
		assertThat(dependencies.doors()).isSameAs(doors);
		assertThat(dependencies.superPowerTimer()).isSameAs(superPower);
		assertThat(dependencies.tickScheduler()).isSameAs(ticks);
	}

	@Test
	@DisplayName("l'état du niveau fourni est utilisable, avec l'échelle de difficulté donnée")
	void theLevelStateIsUsable() {
		System.setProperty(LevelState.LIT_LAMP_PROPERTY, "true");
		try {
			var levelState = configuration.levelState(new DifficultyScale(30));

			levelState.drawLitLampMode(1);

			assertThat(levelState.isLitLampMode()).isTrue();
		} finally {
			System.clearProperty(LevelState.LIT_LAMP_PROPERTY);
		}
	}

	@Test
	@DisplayName("le salon est construit sur les fantômes du jeu")
	void theLobbyIsBuiltOnTheGhosts() {
		var ghosts = mock(GhostsGroup.class);

		assertThat(configuration.lobby(ghosts)).isNotNull();
	}
}
