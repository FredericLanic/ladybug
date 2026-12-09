package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;
import org.springframework.stereotype.Component;

@Component
public class GameModelProgramStarting extends AbstratGameModel implements IGameModelAction {
	public GameModelProgramStarting(GameModelDependencies dependencies) {
		super(dependencies);
	}

	@Override
	public void programBeat() {
		initGame();
		currentGameStatus.setProgramStarting();
		tickScheduler.schedule(GameMainConstants.PROGRAM_STARTING_MILLISECONDS,
		        currentGameStatus::setProgramPresentationStart);
	}
}
