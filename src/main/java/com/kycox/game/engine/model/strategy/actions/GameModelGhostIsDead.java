package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;

public class GameModelGhostIsDead extends AbstratGameModel implements IGameModelAction {
	public GameModelGhostIsDead(GameModelDependencies dependencies) {
		super(dependencies);
	}

	@Override
	public void programBeat() {
		currentGameStatus.setGameEnd();
	}
}
