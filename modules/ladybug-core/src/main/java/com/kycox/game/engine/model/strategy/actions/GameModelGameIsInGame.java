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
import com.kycox.game.tools.Position;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.GameModelManageAction;
import com.kycox.game.engine.model.strategy.IGameModelAction;


public class GameModelGameIsInGame extends AbstratGameModel implements IGameModelAction {

	private final GameModelGameIsPlaying gameModeGameIsPlaying;
	private final GameModelGhostIsDead gameModeGhostIsDead;
	private final GameModelLadybugIsDead gameModeLadybugIsDead;
	private final GameModelLadybugIsDying gameModeLadybugIsDying;
	private final GameModelManageAction gameModelManageAction;

	public GameModelGameIsInGame(GameModelDependencies dependencies,
								 GameModelGameIsPlaying gameModeGameIsPlaying,
								 GameModelGhostIsDead gameModeGhostIsDead,
								 GameModelLadybugIsDead gameModeLadybugIsDead,
								 GameModelLadybugIsDying gameModeLadybugIsDying,
								 GameModelManageAction gameModelManageAction) {
		super(dependencies);
		this.gameModeGameIsPlaying = gameModeGameIsPlaying;
		this.gameModeGhostIsDead = gameModeGhostIsDead;
		this.gameModeLadybugIsDead = gameModeLadybugIsDead;
		this.gameModeLadybugIsDying = gameModeLadybugIsDying;
		this.gameModelManageAction = gameModelManageAction;
	}

	@Override
	public void programBeat() {
		if (ladybug.getStatus() == LadybugStatus.DEAD) {
			gameModelManageAction.changeStrategy(gameModeLadybugIsDead);
		} else if (ladybug.getStatus() == LadybugStatus.DYING) {
			gameModelManageAction.changeStrategy(gameModeLadybugIsDying);
		} else if (releaseEliminatedHumanGhostsThenCheck()) {
			gameModelManageAction.changeStrategy(gameModeGhostIsDead);
		} else {
			gameModelManageAction.changeStrategy(gameModeGameIsPlaying);
		}
		gameModelManageAction.execute();
	}

	/**
	 * Rend à l'ordinateur les fantômes humains éliminés (s'il en reste d'autres),
	 * puis dit si tous sont éliminés (règle C50, étape 5.3).
	 */
	private boolean releaseEliminatedHumanGhostsThenCheck() {
		groupGhosts.releaseEliminatedHumanGhosts();
		return groupGhosts.allHumanGhostsEliminated();
	}
}
