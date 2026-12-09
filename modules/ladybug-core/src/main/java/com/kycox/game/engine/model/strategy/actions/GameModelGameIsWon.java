package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.IGameModelAction;

/**
 * Partie gagnée (idée I24 partie A) : le dernier niveau (`lastLevel`) vient
 * d'être réussi. On affiche l'écran de victoire avec le score final, puis on
 * revient à la présentation, comme après un « game over ».
 */
public class GameModelGameIsWon extends AbstratGameModel implements IGameModelAction {
	/** Durée de l'écran de victoire, en millisecondes. */
	static final long WINNING_MILLISECONDS = 5000;

	public GameModelGameIsWon(GameModelDependencies dependencies) {
		super(dependencies);
	}

	@Override
	public void programBeat() {
		currentGameStatus.setGameWinning();
		tickScheduler.schedule(WINNING_MILLISECONDS, currentGameStatus::setProgramPresentationStart);
	}
}
