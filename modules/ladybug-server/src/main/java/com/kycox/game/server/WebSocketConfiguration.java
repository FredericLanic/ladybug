package com.kycox.game.server;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;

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

	@Bean(destroyMethod = "close")
	public GameRegistry gameRegistry(ApplicationContext server, @Value("${ladybug.maxGames:3}") int maxGames) {
		return new GameRegistry(maxGames, new GameFactory(server));
	}

	/** Les fils qui écrivent vers les navigateurs : un fil virtuel par file à vider. */
	@Bean(destroyMethod = "shutdownNow")
	public ExecutorService messageSender() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}

	@Bean
	public GameWebSocketHandler gameWebSocketHandler(GameRegistry gameRegistry, MessageCodec messageCodec,
	        ExecutorService messageSender) {
		return new GameWebSocketHandler(gameRegistry, messageCodec, messageSender);
	}

	@Bean
	public WebSocketConfigurer webSocketConfigurer(GameWebSocketHandler gameWebSocketHandler) {
		return registry -> registry.addHandler(gameWebSocketHandler, PATH);
	}
}
