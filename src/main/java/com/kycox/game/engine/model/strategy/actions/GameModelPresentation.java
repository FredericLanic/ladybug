package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;
import lombok.Setter;
import org.springframework.stereotype.Component;


@Setter
@Component
public class GameModelPresentation extends AbstratGameModel implements IGameModelAction {
	public GameModelPresentation(GameModelDependencies dependencies) {
		super(dependencies);
	}


	private void moveBodies() {
		ladybug.move(maze);
		moveGhosts();
	}

	private void moveGhosts() {
		groupGhosts.moveWithoutPlayerRequests(ladybug, maze);
	}

	@Override
	public void programBeat() {
		setBodiesActions();
		moveBodies();
		setSoundRequests();
	}

	private void setBodiesActions() {
		ladybug.setActions(maze);
		groupGhosts.setActions(ladybug, maze);
	}
}
