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

import com.kycox.game.maze.repo.LevelRepository;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.IGameModelAction;


public class GameModelAskKeepPreviousGameLevel extends AbstratGameModel implements IGameModelAction {
	private final LevelRepository levelRepository;

	public GameModelAskKeepPreviousGameLevel(GameModelDependencies dependencies, LevelRepository levelRepository) {
		super(dependencies);
		this.levelRepository = levelRepository;
	}

	private void moveBodies() {
		ladybug.move(maze);
		moveGhosts();
	}

	private void moveGhosts() {
		groupGhosts.moveWithoutPlayerRequests(ladybugs, maze);
	}

	@Override
	public void programBeat() {
		if (levelRepository.getNumLevel() == 0) {
			currentGameStatus.setGameStart();
		} else {
			setBodiesActions();
			moveBodies();
			setSoundRequests();
		}
	}

	private void setBodiesActions() {
		ladybugs.setActions(maze);
		groupGhosts.setActions(ladybugs, maze);
	}
}
