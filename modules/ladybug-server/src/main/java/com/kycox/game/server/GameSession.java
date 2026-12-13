package com.kycox.game.server;

import org.springframework.context.ConfigurableApplicationContext;

import com.kycox.game.engine.controller.NetworkController;
import com.kycox.game.engine.controller.WaitingRoom;
import com.kycox.game.engine.model.GameLoop;

/** Une partie du serveur : son contexte Spring, et ce que le réseau y appelle. */
public class GameSession implements AutoCloseable {
	private final ConfigurableApplicationContext context;

	public GameSession(ConfigurableApplicationContext context) {
		this.context = context;
	}

	public GameLoop gameLoop() {
		return bean(GameLoop.class);
	}

	public NetworkController controller() {
		return bean(NetworkController.class);
	}

	public WaitingRoom room() {
		return bean(WaitingRoom.class);
	}

	public ClientSessions clients() {
		return bean(ClientSessions.class);
	}

	/** Un objet du jeu de cette partie. */
	public <T> T bean(Class<T> type) {
		return context.getBean(type);
	}

	/** Arrête la boucle et libère les objets. Jamais depuis le fil du jeu de cette partie. */
	@Override
	public void close() {
		context.close();
	}
}
