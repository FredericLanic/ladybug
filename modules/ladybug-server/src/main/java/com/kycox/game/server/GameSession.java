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
