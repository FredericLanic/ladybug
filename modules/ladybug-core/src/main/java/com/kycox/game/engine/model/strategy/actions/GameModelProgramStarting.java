package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;

public class GameModelProgramStarting extends AbstratGameModel implements IGameModelAction {
	public GameModelProgramStarting(GameModelDependencies dependencies) {
		super(dependencies);
	}

	@Override
	public void programBeat() {
		initGame();
		currentGameStatus.setProgramStarting();
		// pas d'écran d'accueil : le menu vient dès le battement suivant
		tickScheduler.schedule(0, currentGameStatus::setProgramPresentationStart);
	}
}
