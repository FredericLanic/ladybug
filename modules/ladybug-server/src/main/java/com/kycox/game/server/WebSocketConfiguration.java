package com.kycox.game.server;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;

import com.kycox.game.engine.controller.NetworkController;
import com.kycox.game.engine.controller.WaitingRoom;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.protocol.MessageCodec;

/** Branchement du WebSocket (étape W3) : l'adresse {@value #PATH}. */
@Configuration
@EnableWebSocket
public class WebSocketConfiguration {
	static final String PATH = "/game";

	@Bean
	public MessageCodec messageCodec() {
		return new MessageCodec();
	}

	@Bean
	public ClientSessions clientSessions(MessageCodec messageCodec, ConnectedPlayers connectedPlayers) {
		return new ClientSessions(messageCodec, player -> connectedPlayers.characterOf(player).orElse(null));
	}

	/** Les fils qui écrivent vers les navigateurs : un fil virtuel par file à vider. */
	@Bean(destroyMethod = "shutdownNow")
	public ExecutorService messageSender() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}

	@Bean
	public GameWebSocketHandler gameWebSocketHandler(NetworkController networkController, WaitingRoom waitingRoom,
	        GameLoop gameLoop, ClientSessions clientSessions, MessageCodec messageCodec,
	        ExecutorService messageSender) {
		return new GameWebSocketHandler(networkController, waitingRoom, gameLoop, clientSessions, messageCodec,
		        messageSender);
	}

	@Bean
	public WebSocketConfigurer webSocketConfigurer(GameWebSocketHandler gameWebSocketHandler) {
		return registry -> registry.addHandler(gameWebSocketHandler, PATH);
	}
}
