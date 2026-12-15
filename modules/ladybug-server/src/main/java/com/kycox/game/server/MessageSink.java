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

import java.util.function.Function;

import com.kycox.game.protocol.ServerMessage;

/** Ce qui envoie les messages aux navigateurs (le WebSocket, depuis W3). */
@FunctionalInterface
public interface MessageSink {
	/** Le même message pour tous. */
	void send(ServerMessage message);

	/**
	 * Un message par point de vue (mode lampe).
	 *
	 * @param messageFor le message d'un personnage, ou celui des spectateurs pour {@code null}
	 */
	default void sendToEach(Function<String, ServerMessage> messageFor) {
		send(messageFor.apply(null));
	}

	/**
	 * Un message pour les navigateurs dont le joueur tient ce personnage ; personne d'autre
	 * ne le reçoit. Par défaut, rien n'est envoyé.
	 */
	default void sendToCharacter(String character, ServerMessage message) {
	}
}
