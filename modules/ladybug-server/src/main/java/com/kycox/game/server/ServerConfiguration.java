package com.kycox.game.server;

import java.util.List;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.engine.controller.NetworkController;
import com.kycox.game.engine.controller.WaitingRoom;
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

	/**
	 * La boucle démarre avec le serveur et s'arrête avec lui. Les tests la coupent
	 * avec {@code ladybug.server.autostart=false} pour rester maîtres du temps.
	 */
	@Bean(initMethod = "start", destroyMethod = "stop")
	@ConditionalOnProperty(name = "ladybug.server.autostart", matchIfMissing = true)
	public ScheduledGameLoop scheduledGameLoop(GameLoop gameLoop) {
		return new ScheduledGameLoop(gameLoop, Executors.newSingleThreadScheduledExecutor());
	}

	@Bean
	public NetworkController networkController(GameLoop gameLoop, ConnectedPlayers connectedPlayers,
	        GameModel gameModel) {
		return new NetworkController(gameLoop, connectedPlayers, gameModel);
	}

	@Bean
	public WaitingRoom waitingRoom(GameLoop gameLoop, ConnectedPlayers connectedPlayers, GameModel gameModel,
	        GhostsGroup groupGhosts, Lobby lobby, List<MessageSink> sinks) {
		return new WaitingRoom(gameLoop, connectedPlayers, gameModel,
		        () -> groupGhosts.getGhosts().stream().map(Ghost::getName).toList(), 1 + lobby.maxHumanGhosts(),
		        message -> sinks.forEach(sink -> sink.send(message)));
	}

	@Bean
	public MessageFactory messageFactory(@Value("${ladybug.debug:false}") boolean debug) {
		return new MessageFactory(debug);
	}

	@Bean
	public GameBroadcaster gameBroadcaster(MessageFactory messageFactory, List<MessageSink> sinks) {
		return new GameBroadcaster(messageFactory, sinks);
	}

	@Bean
	public ConnectedPlayers connectedPlayers(GhostsGroup groupGhosts, PlayerInputs playerInputs, Lobby lobby) {
		return new ConnectedPlayers(groupGhosts, playerInputs, lobby);
	}
}
