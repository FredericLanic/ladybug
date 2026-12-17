/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game.server;

import java.time.Clock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;

import com.kycox.game.protocol.MessageCodec;

/** Branchement du WebSocket (étape W3) : l'adresse {@value #PATH}. */
@Configuration
@EnableWebSocket
public class WebSocketConfiguration {
	static final String PATH = "/game";
	static final int MAX_MESSAGE_SIZE = 4096;

	@Bean
	public MessageCodec messageCodec() {
		return new MessageCodec();
	}

	@Bean(destroyMethod = "close")
	public GameRegistry gameRegistry(ApplicationContext server, @Value("${ladybug.maxGames:3}") int maxGames) {
		return new GameRegistry(maxGames, new GameFactory(server));
	}

	/** La partie commune tourne dès que le serveur est prêt, avant le premier navigateur. */
	@Bean
	public ApplicationListener<ApplicationReadyEvent> sharedGameOpening(GameRegistry gameRegistry) {
		return ready -> gameRegistry.shared();
	}

	/** Les fils qui écrivent vers les navigateurs : un fil virtuel par file à vider. */
	@Bean(destroyMethod = "shutdownNow")
	public ExecutorService messageSender() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}

	@Bean
	public GameWebSocketHandler gameWebSocketHandler(GameRegistry gameRegistry, MessageCodec messageCodec,
	        ExecutorService messageSender, @Value("${ladybug.maxConnections:30}") int maxConnections,
	        @Value("${ladybug.maxMessagesPerSecond:60}") int messagesPerSecond,
	        @Value("${ladybug.maxUnknownCodes:10}") int unknownCodes) {
		return new GameWebSocketHandler(gameRegistry, messageCodec, messageSender,
		        new ConnectionLimits(maxConnections, messagesPerSecond, unknownCodes), Clock.systemUTC());
	}

	/** Les messages du navigateur sont courts : au-delà, la connexion est coupée. */
	@Bean
	public ServletServerContainerFactoryBean webSocketContainer() {
		var container = new ServletServerContainerFactoryBean();
		container.setMaxTextMessageBufferSize(MAX_MESSAGE_SIZE);
		return container;
	}

	@Bean
	public WebSocketConfigurer webSocketConfigurer(GameWebSocketHandler gameWebSocketHandler) {
		return registry -> registry.addHandler(gameWebSocketHandler, PATH);
	}
}
