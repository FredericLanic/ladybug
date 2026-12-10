package com.kycox.game.server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.PlayerInputs;

/** Les objets propres au serveur, en plus de ceux du jeu. */
@Configuration
public class ServerConfiguration {

	@Bean
	public GameLoop gameLoop(GameModel gameModel) {
		return new GameLoop(gameModel);
	}

	@Bean
	public ConnectedPlayers connectedPlayers(GhostsGroup groupGhosts, PlayerInputs playerInputs, Lobby lobby) {
		return new ConnectedPlayers(groupGhosts, playerInputs, lobby);
	}
}
