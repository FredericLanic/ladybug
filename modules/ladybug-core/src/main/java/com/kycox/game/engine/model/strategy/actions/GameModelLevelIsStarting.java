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

import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;
import com.kycox.game.snapshot.OpeningStep;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GameModelLevelIsStarting extends AbstratGameModel implements IGameModelAction {

	private static final Logger logger = LoggerFactory.getLogger(GameModelLevelIsStarting.class);
	@Setter
	private long beginningDuration;
	private final Fruits fruits;

	public GameModelLevelIsStarting(GameModelDependencies dependencies, Fruits fruits) {
		super(dependencies);
		this.fruits = fruits;
	}

	/**
	 * Initialise le niveau en fonction du niveau précédent
	 */
	private void initLevel() {
		logger.info("Initialize level");
		// suppression des composants techniques du niveau précédent
		removePreviousLevelTasks();
		currentGameStatus.setGameStart();
		// incrémente le numéro du niveau
		currentGameStatus.getStoredNumLevel();;
		currentGameStatus.updateNextLevel();
		// recopie les paramètres du niveau dans les données flottantes du niveau
		prepareMaze(currentGameStatus.getNumLevel(), true);
		// initialisation du super power
		groupGhosts.setFear(false);
		// initialise les fruits
		fruits.init();
		// init litLampMode
		levelState.drawLitLampMode(currentGameStatus.getNumLevel());
		levelState.drawLevelMusic();
		// on continue le level : les Ladybug encore en jeu repartent vivants
		continueLevel();
	}

	@Override
	public void programBeat() {
		initLevel();
		currentGameStatus.setLevelStarting();
		if (levelState.takeOpeningRequest()) {
			playOpening();
		} else {
			levelState.showOpening(OpeningStep.NONE);
			tickScheduler.schedule(beginningDuration, currentGameStatus::setInGame);
		}
		setSoundRequests();
	}

	/** Une étape du départ après l'autre ; la partie commence quand la dernière est passée. */
	private void playOpening() {
		for (var step : OpeningStep.values()) {
			if (step == OpeningStep.LEVEL) {
				levelState.showOpening(step);
			} else {
				tickScheduler.schedule(step.ordinal() * OpeningStep.STEP_MILLISECONDS, () -> levelState.showOpening(step));
			}
		}
		tickScheduler.schedule(OpeningStep.totalMilliseconds(), currentGameStatus::setInGame);
	}

	/**
	 * Suppression des tâches du niveau qui est terminé (succès, échec ou pas de
	 * niveau).
	 */
	private void removePreviousLevelTasks() {
		// arrêt des timers super power
		superPowerTimer.forcedStop();
	}
}
