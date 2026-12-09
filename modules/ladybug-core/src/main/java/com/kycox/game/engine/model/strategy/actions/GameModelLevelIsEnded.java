package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;
import com.kycox.game.tools.maths.DifficultyScale;
import lombok.Setter;

@Setter
public class GameModelLevelIsEnded extends AbstratGameModel implements IGameModelAction {
	private final DifficultyScale difficultyScale;

	public GameModelLevelIsEnded(GameModelDependencies dependencies, DifficultyScale difficultyScale) {
		super(dependencies);
		this.difficultyScale = difficultyScale;
	}

	private long endingLevelMilliseconds;

	@Override
	public void programBeat() {
		newSounds.initSounds();
		if (difficultyScale.isLastLevel(currentGameStatus.getNumLevel())) {
			// I24 : dernier niveau réussi, la partie est gagnée et n'est plus à reprendre
			currentGameStatus.initNumLevel();
			currentGameStatus.setGameWon();
			return;
		}
		currentGameStatus.setLevelEnding();
		currentGameStatus.storeNumLevel();
		tickScheduler.schedule(endingLevelMilliseconds, currentGameStatus::setLevelStart);
	}
}
