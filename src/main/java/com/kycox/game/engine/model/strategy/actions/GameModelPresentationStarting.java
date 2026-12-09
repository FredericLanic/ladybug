package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;

public class GameModelPresentationStarting extends AbstratGameModel implements IGameModelAction {

	public GameModelPresentationStarting(GameModelDependencies dependencies) {
		super(dependencies);
	}

	@Override
	public void programBeat() {
		initGame();
		currentGameStatus.setProgramPresentation();
	}
}
