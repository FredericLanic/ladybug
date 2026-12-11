package com.kycox.game.engine.controller;

import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Le clavier des joueurs connectés (étape W2b). Les messages arrivent sur les
 * fils du réseau : rien n'est touché sur place, l'ordre est déposé dans la
 * {@link GameLoop}, qui l'exécute sur le fil du jeu (pattern <b>Command</b>).
 * Les arrivées, les personnages et le départ sont l'affaire de la
 * {@link WaitingRoom}.
 */
public class NetworkController {
	private final GameLoop gameLoop;
	private final ConnectedPlayers players;
	private final GameModel gameModel;

	public NetworkController(GameLoop gameLoop, ConnectedPlayers players, GameModel gameModel) {
		this.gameLoop = gameLoop;
		this.players = players;
		this.gameModel = gameModel;
	}

	/**
	 * Une direction demandée par un compte. Comme au clavier, elle ne compte que
	 * pendant une partie ; elle est ignorée si le compte ne joue personne.
	 */
	public void move(String account, MoveDirection direction) {
		gameLoop.submit(() -> {
			if (gameModel.isInGame()) {
				players.inputOf(account).ifPresent(input -> input.request(positionOf(direction)));
			}
		});
	}

	private static Position positionOf(MoveDirection direction) {
		return switch (direction) {
			case UP -> GameMainConstants.POINT_UP;
			case DOWN -> GameMainConstants.POINT_DOWN;
			case LEFT -> GameMainConstants.POINT_LEFT;
			case RIGHT -> GameMainConstants.POINT_RIGHT;
		};
	}
}
