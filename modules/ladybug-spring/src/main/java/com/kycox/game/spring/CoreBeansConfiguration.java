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
import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.SnapshotPublisher;
import com.kycox.game.engine.model.strategy.GameModelManageAction;
import com.kycox.game.engine.model.strategy.ManageActionContext;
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
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.engine.sound.SoundDurations;
import com.kycox.game.engine.sound.WavSoundDurations;
import com.kycox.game.maze.ManageLevel;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.repo.LevelRepository;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.tools.maths.DoorPowerPolicy;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * Assemblage Spring des objets du cœur (étape 8.5c-5) : ces classes ne portent plus
 * {@code @Component}, c'est ce fichier qui les crée et leur donne leurs voisines.
 *
 * <p>Les états du jeu ({@code IGameModelAction}) sont, eux, trouvés par
 * {@link GameStatesConfiguration}.
 */
@Configuration
public class CoreBeansConfiguration {

	@Bean
	public LadybugDying ladybugDying() {
		return new LadybugDying();
	}

	@Bean
	public PlayerInputs playerInputs(Ladybug ladybug, GhostsGroup ghostsGroup) {
		return new PlayerInputs(ladybug, ghostsGroup);
	}

	@Bean
	public Fruits fruits() {
		return new Fruits();
	}

	@Bean
	public GameMessaging gameMessaging(LadybugMessagesBundle ladybugMessagesBundle) {
		return new GameMessaging(ladybugMessagesBundle);
	}

	@Bean
	public CurrentProgramStatus currentProgramStatus(LevelRepository levelRepository) {
		return new CurrentProgramStatus(levelRepository);
	}

	/** Les portes : la règle de pouvoir est facultative (elle vient du XML). */
	@Bean
	public Doors doors(Maze maze, LadybugsGroup ladybugs, GhostsGroup groupGhosts, CurrentProgramStatus status,
	        Optional<DoorPowerPolicy> powerPolicy) {
		return new Doors(maze, ladybugs, groupGhosts, status, powerPolicy);
	}

	/** Le modèle du jeu ; son {@code init()} règle les durées dès que Spring l'a construit. */
	@Bean(initMethod = "init")
	public GameModel gameModel(CurrentProgramStatus currentProgramStatus, GameMessaging gameMessaging,
	        GameModelManageAction gameModelManageAction, Score gameScore, GhostsGroup groupGhosts,
	        GroupMessages groupMessages, Ladybug ladybug, LadybugsGroup ladybugs, LadybugDying ladybugDying,
	        NewSounds newSounds, Maze maze, LevelState levelState, ManageActionContext manageActionContext, SnapshotPublisher snapshotPublisher,
	        TickScheduler tickScheduler, SuperPowerTimer superPowerTimer, SoundDurations soundDurations, Lobby lobby,
	        PlayerInputs playerInputs) {
		return new GameModel(currentProgramStatus, gameMessaging, gameModelManageAction, gameScore, groupGhosts,
		        groupMessages, ladybug, ladybugs, ladybugDying, newSounds, maze, levelState, manageActionContext,
		        snapshotPublisher, tickScheduler, superPowerTimer, soundDurations, lobby, playerInputs);
	}

	@Bean
	public GameModelManageAction gameModelManageAction() {
		return new GameModelManageAction();
	}

	@Bean
	public ManageActionContext manageActionContext(GameModelProgramStarting gameModelProgramStarting,
	        GameModelPresentationStarting gameModelPresentationStarting, GameModelPresentation gameModelPresentation,
	        GameModelGameIsStarting gameModelGameIsStarting, GameModelLevelIsStarting gameModelLevelIsStarting,
	        GameModelGameIsInGame gameModelGameIsInGame, GameModelGameAskForceEndGame gameModelGameAskForceEndGame,
	        GameModelLevelIsEnded gameModelLevelIsEnded, GameModelLevelIsEnding gameModelLevelIsEnding,
	        GameModelGameIsEnding gameModelGameIsEnding, GameModelGameIsWon gameModelGameIsWon,
	        GameModelNoAction gameModelNoAction, GameModelAskKeepPreviousGameLevel gameModelAskKeepPreviousGameLevel) {
		return new ManageActionContext(gameModelProgramStarting, gameModelPresentationStarting, gameModelPresentation,
		        gameModelGameIsStarting, gameModelLevelIsStarting, gameModelGameIsInGame, gameModelGameAskForceEndGame,
		        gameModelLevelIsEnded, gameModelLevelIsEnding, gameModelGameIsEnding, gameModelGameIsWon,
		        gameModelNoAction,
		        gameModelAskKeepPreviousGameLevel);
	}

	@Bean
	public GroupMessages groupMessages() {
		return new GroupMessages();
	}

	@Bean
	public Score score(Fruits fruits) {
		return new Score(fruits);
	}

	@Bean
	public SoundDurations soundDurations() {
		return new WavSoundDurations();
	}

	@Bean
	public NewSounds newSounds() {
		return new NewSounds();
	}

	@Bean
	public Maze maze(ManageLevel manageLevel) {
		return new Maze(manageLevel);
	}

	@Bean
	public LocalPreferences localPreferences() {
		return new LocalPreferences();
	}

	@Bean
	public SuperPowerTimer superPowerTimer() {
		return new SuperPowerTimer();
	}

	@Bean
	public TickScheduler tickScheduler() {
		return new TickScheduler();
	}
}
