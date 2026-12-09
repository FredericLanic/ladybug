package com.kycox.game.engine.model.strategy;


public class GameModelManageAction {
	private IGameModelAction iGameModelAction;

	public void changeStrategy(IGameModelAction iGameModelAction) {
		this.iGameModelAction = iGameModelAction;
	}

	public void execute() {
		iGameModelAction.programBeat();
	}
}
