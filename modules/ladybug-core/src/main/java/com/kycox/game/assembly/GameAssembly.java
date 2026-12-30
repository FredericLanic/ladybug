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
package com.kycox.game.assembly;

import java.util.Optional;

import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.GameModelManageAction;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.engine.sound.WavSoundDurations;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.repo.LevelRepository;
import com.kycox.game.tools.maths.DifficultyScale;
import com.kycox.game.tools.maths.DoorPowerPolicy;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * La fabrique d'une partie avec les réglages du jeu, sans Spring.
 */
public final class GameAssembly {

	/** Idée I24 : la difficulté ne monte plus à partir de ce niveau, le réussir gagne la partie. */
	private static final int LAST_LEVEL = 30;
	/** 7 bis.1 : Ladybug ouvre les portes dès le niveau 4. */
	private static final int LADYBUG_OPENS_DOORS_FROM = 4;
	/** Un premier fantôme les ouvre dès le niveau 9, puis un de plus tous les 3 niveaux. */
	private static final int GHOSTS_OPEN_DOORS_FROM = 9;
	private static final int LEVELS_BETWEEN_DOOR_GHOSTS = 3;

	private GameAssembly() {
	}

	/**
	 * @param settings ce qui dépend de la machine
	 * @return une partie neuve, au statut de départ
	 */
	public static AssembledGame assemble(AssemblySettings settings) {
		var difficulty = new DifficultyScale(LAST_LEVEL, LAST_LEVEL);
		var characters = Characters.create(difficulty);
		var inputs = new PlayerInputs(characters.ladybugs(), characters.ghosts());
		var model = model(settings, difficulty, characters, inputs);
		model.init();
		return new AssembledGame(model, inputs);
	}

	private static GameModel model(AssemblySettings settings, DifficultyScale difficulty, Characters characters,
	        PlayerInputs inputs) {
		var fruits = new Fruits();
		var dependencies = dependencies(settings, difficulty, characters, fruits);
		var manageAction = new GameModelManageAction();
		var states = GameStates.create(dependencies, fruits, difficulty, manageAction);
		return new GameModel(dependencies.currentGameStatus(), dependencies.gameMessaging(), manageAction,
		        dependencies.gameScore(), dependencies.groupGhosts(), dependencies.groupMessages(),
		        dependencies.ladybug(), dependencies.ladybugs(), dependencies.ladybugDying(),
		        dependencies.newSounds(), dependencies.maze(), dependencies.levelState(), states, settings.publisher(),
		        dependencies.tickScheduler(), dependencies.superPowerTimer(), new WavSoundDurations(), inputs);
	}

	/** Les objets partagés par le modèle et tous ses états. */
	private static GameModelDependencies dependencies(AssemblySettings settings, DifficultyScale difficulty,
	        Characters characters, Fruits fruits) {
		var status = new CurrentProgramStatus(new LevelRepository(settings.saveDirectory().toString()));
		var maze = new Maze(LevelCatalog.load(settings.workingDirectory()));
		return new GameModelDependencies(status, new GameMessaging(settings.messages()), new Score(fruits),
		        characters.ghosts(), new GroupMessages(), characters.firstLadybug(), characters.ladybugs(),
		        new LadybugDying(), new NewSounds(), maze, new LevelState(difficulty),
		        doors(maze, characters, status), new SuperPowerTimer(), new TickScheduler());
	}

	private static Doors doors(Maze maze, Characters characters, CurrentProgramStatus status) {
		var policy = new DoorPowerPolicy(LADYBUG_OPENS_DOORS_FROM, GHOSTS_OPEN_DOORS_FROM,
		        LEVELS_BETWEEN_DOOR_GHOSTS);
		return new Doors(maze, characters.ladybugs(), characters.ghosts(), status, Optional.of(policy));
	}
}
