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

import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.GameModelManageAction;
import com.kycox.game.engine.model.strategy.ManageActionContext;
import com.kycox.game.engine.model.strategy.actions.GameModelGameAskForceEndGame;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsEnding;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsInGame;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsPlaying;
import com.kycox.game.engine.model.strategy.actions.GameModelGameIsWon;
import com.kycox.game.engine.model.strategy.actions.GameModelLadybugIsDead;
import com.kycox.game.engine.model.strategy.actions.GameModelLadybugIsDying;
import com.kycox.game.engine.model.strategy.actions.GameModelLevelIsEnded;
import com.kycox.game.engine.model.strategy.actions.GameModelLevelIsEnding;
import com.kycox.game.engine.model.strategy.actions.GameModelLevelIsStarting;
import com.kycox.game.engine.model.strategy.actions.GameModelNoAction;
import com.kycox.game.engine.model.strategy.actions.GameModelPresentation;
import com.kycox.game.engine.model.strategy.actions.GameModelPresentationStarting;
import com.kycox.game.engine.model.strategy.actions.GameModelProgramStarting;
import com.kycox.game.tools.maths.DifficultyScale;

/** Les états du jeu, que Spring trouve seul sur PC. */
final class GameStates {

	private GameStates() {
	}

	static ManageActionContext create(GameModelDependencies dependencies, Fruits fruits, DifficultyScale difficulty,
	        GameModelManageAction manageAction) {
		return new ManageActionContext(new GameModelProgramStarting(dependencies),
		        new GameModelPresentationStarting(dependencies), new GameModelPresentation(dependencies),
		        new GameModelLevelIsStarting(dependencies, fruits), inGame(dependencies, fruits, manageAction),
		        new GameModelGameAskForceEndGame(dependencies),
		        new GameModelLevelIsEnded(dependencies, difficulty), new GameModelLevelIsEnding(dependencies),
		        new GameModelGameIsEnding(dependencies), new GameModelGameIsWon(dependencies),
		        new GameModelNoAction(dependencies));
	}

	private static GameModelGameIsInGame inGame(GameModelDependencies dependencies, Fruits fruits,
	        GameModelManageAction manageAction) {
		return new GameModelGameIsInGame(dependencies, new GameModelGameIsPlaying(dependencies, fruits),
		        new GameModelLadybugIsDead(dependencies), new GameModelLadybugIsDying(dependencies), manageAction);
	}
}
