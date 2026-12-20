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
package com.kycox.game.engine.model.strategy;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.model.strategy.actions.*;

import java.util.EnumMap;

public class ManageActionContext {
	private final EnumMap<GameStatus, IGameModelAction> mapGameContext = new EnumMap<>(GameStatus.class);
	private final GameModelGameIsEnding gameModelGameIsEnding;
	private final GameModelLevelIsStarting gameModelLevelIsStarting;
	private final GameModelLevelIsEnded gameModelLevelIsEnded;
	private final GameModelGameIsInGame gameModelGameIsInGame;

	public ManageActionContext(GameModelProgramStarting gameModelProgramStarting,
							   GameModelPresentationStarting gameModelPresentationStarting,
							   GameModelPresentation gameModelPresentation,
							   GameModelGameIsStarting gameModelGameIsStarting,
							   GameModelLevelIsStarting gameModelLevelIsStarting,
							   GameModelGameIsInGame gameModelGameIsInGame,
							   GameModelGameAskForceEndGame gameModelGameAskForceEndGame,
							   GameModelLevelIsEnded gameModelLevelIsEnded,
							   GameModelLevelIsEnding gameModelLevelIsEnding,
							   GameModelGameIsEnding gameModelGameIsEnding,
							   GameModelGameIsWon gameModelGameIsWon,
							   GameModelNoAction gameModelNoAction,
							   GameModelAskKeepPreviousGameLevel gameModelAskKeepPreviousGameLevel) {
		this.gameModelGameIsEnding = gameModelGameIsEnding;
		this.gameModelLevelIsStarting = gameModelLevelIsStarting;
		this.gameModelLevelIsEnded = gameModelLevelIsEnded;
		this.gameModelGameIsInGame = gameModelGameIsInGame;

		mapGameContext.put(GameStatus.PROGRAM_START, gameModelProgramStarting);
		mapGameContext.put(GameStatus.PROGRAM_PRESENTATION_START, gameModelPresentationStarting);
		mapGameContext.put(GameStatus.PROGRAM_PRESENTATION, gameModelPresentation);
		// le salon (20.3) : même fond que la présentation, les fantômes se promènent
		mapGameContext.put(GameStatus.PROGRAM_LOBBY, gameModelPresentation);
		mapGameContext.put(GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL, gameModelAskKeepPreviousGameLevel);
		mapGameContext.put(GameStatus.GAME_START, gameModelGameIsStarting);
		mapGameContext.put(GameStatus.LEVEL_START, gameModelLevelIsStarting);
		mapGameContext.put(GameStatus.IN_GAME, gameModelGameIsInGame);
		mapGameContext.put(GameStatus.ASK_FORCE_END_GAME, gameModelGameAskForceEndGame);
		mapGameContext.put(GameStatus.LEVEL_END, gameModelLevelIsEnded);
		mapGameContext.put(GameStatus.LEVEL_ENDING, gameModelLevelIsEnding);
		mapGameContext.put(GameStatus.GAME_END, gameModelGameIsEnding);
		mapGameContext.put(GameStatus.GAME_WON, gameModelGameIsWon);
		mapGameContext.put(GameStatus.NO_STATUS, gameModelNoAction);
	}

	public IGameModelAction getStrategyStatusAction(GameStatus gameStatus) {
		IGameModelAction searchAction = mapGameContext.get(gameStatus);
		if (searchAction != null) {
			return searchAction;
		} else {
			return getNoAction();
		}
	}

	public IGameModelAction getNoAction() {
		return mapGameContext.get(GameStatus.NO_STATUS);
	}

	public void setBeginningDuration(long beginningMilliseconds) {
		gameModelLevelIsStarting.setBeginningDuration(beginningMilliseconds);
	}

	public void setTimeEndingMilliseconds(long timeEndingMilliseconds) {
		gameModelGameIsEnding.setTimeEnding(timeEndingMilliseconds);
	}

	public void setEndingLevelMilliseconds(long endingLevelMilliseconds) {
		gameModelLevelIsEnded.setEndingLevelMilliseconds(endingLevelMilliseconds);
	}
}
