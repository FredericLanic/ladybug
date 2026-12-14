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
package com.kycox.game.spring;

import com.kycox.game.body.LadybugsGroup;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.SnapshotPublisher;
import com.kycox.game.engine.model.strategy.actions.GameModelAskKeepPreviousGameLevel;
import com.kycox.game.engine.model.strategy.actions.GameModelGameAskForceEndGame;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsEnding;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsWon;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsInGame;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsStarting;
import com.kycox.game.engine.model.strategy.actions.GameModelLevelIsEnded;
import com.kycox.game.engine.model.strategy.actions.GameModelLevelIsEnding;
import com.kycox.game.engine.model.strategy.actions.GameModelLevelIsStarting;
import com.kycox.game.engine.model.strategy.actions.GameModelNoAction;
import com.kycox.game.engine.model.strategy.actions.GameModelPresentation;
import com.kycox.game.engine.model.strategy.actions.GameModelPresentationStarting;
import com.kycox.game.engine.model.strategy.actions.GameModelProgramStarting;
import com.kycox.game.engine.sound.SoundDurations;
import com.kycox.game.maze.ManageLevel;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.repo.LevelRepository;
import com.kycox.game.snapshot.GameSnapshot;

/**
 * Les fabriques de beans du cœur (8.5d-3) : chacune rend un objet neuf, relié aux objets reçus.
 * Le jeu complet les teste aussi par les parties du desktop ; ce test vérifie le module seul.
 */
class CoreBeansConfigurationTest {
	private final CoreBeansConfiguration configuration = new CoreBeansConfiguration();

	@Test
	@DisplayName("les fabriques sans paramètre rendent chacune un objet")
	void factoriesWithoutParametersReturnAnObject() {
		assertThat(configuration.ladybugDying()).isNotNull();
		assertThat(configuration.fruits()).isNotNull();
		assertThat(configuration.gameModelManageAction()).isNotNull();
		assertThat(configuration.groupMessages()).isNotNull();
		assertThat(configuration.newSounds()).isNotNull();
		assertThat(configuration.localPreferences()).isNotNull();
		assertThat(configuration.superPowerTimer()).isNotNull();
		assertThat(configuration.tickScheduler()).isNotNull();
	}

	@Test
	@DisplayName("les fabriques à paramètres rendent un objet construit avec ce qu'elles reçoivent")
	void factoriesWithParametersReturnAnObject() {
		var ladybug = mock(Ladybug.class);
		var ghosts = mock(GhostsGroup.class);
		var status = configuration.currentProgramStatus(mock(LevelRepository.class));
		var maze = configuration.maze(mock(ManageLevel.class));

		assertThat(status).isNotNull();
		assertThat(maze).isNotNull();
		assertThat(configuration.playerInputs(ladybug, ghosts)).isNotNull();
		assertThat(configuration.gameMessaging(mock(LadybugMessagesBundle.class))).isNotNull();
		assertThat(configuration.score(configuration.fruits())).isNotNull();
		assertThat(configuration.doors(maze, new LadybugsGroup(List.of(ladybug)), ghosts, status, Optional.empty())).isNotNull();
	}

	@Test
	@DisplayName("le contexte des actions et le modèle du jeu sont assemblés")
	void actionContextAndGameModelAreAssembled() {
		var context = configuration.manageActionContext(mock(GameModelProgramStarting.class),
		        mock(GameModelPresentationStarting.class), mock(GameModelPresentation.class),
		        mock(GameModelGameIsStarting.class), mock(GameModelLevelIsStarting.class),
		        mock(GameModelGameIsInGame.class), mock(GameModelGameAskForceEndGame.class),
		        mock(GameModelLevelIsEnded.class), mock(GameModelLevelIsEnding.class),
		        mock(GameModelGameIsEnding.class), mock(GameModelGameIsWon.class), mock(GameModelNoAction.class),
		        mock(GameModelAskKeepPreviousGameLevel.class));
		var ladybug = mock(Ladybug.class);
		var ghosts = mock(GhostsGroup.class);

		var model = configuration.gameModel(mock(CurrentProgramStatus.class), configuration.gameMessaging(mock(
		        LadybugMessagesBundle.class)), configuration.gameModelManageAction(), configuration.score(configuration
		                .fruits()), ghosts, configuration.groupMessages(), ladybug, mock(LadybugsGroup.class), configuration.ladybugDying(),
		        configuration.newSounds(), mock(Maze.class), mock(LevelState.class), context,
		        mock(SnapshotPublisher.class), configuration.tickScheduler(), configuration.superPowerTimer(),
		        mock(SoundDurations.class), mock(Lobby.class), configuration.playerInputs(ladybug, ghosts));

		assertThat(context).isNotNull();
		assertThat(model).isNotNull();
	}

	@Test
	@DisplayName("l'événement Spring transporte la photo du jeu et sa source")
	void eventCarriesTheSnapshot() {
		var snapshot = mock(GameSnapshot.class);
		var source = new Object();

		var event = new EventGameModel(source, snapshot);

		assertThat(event.getSnapshot()).isSameAs(snapshot);
		assertThat(event.getSource()).isSameAs(source);
	}
}
