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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import org.springframework.web.socket.TextMessage;

import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ServerMessage;

/**
 * Les navigateurs accueillis, qui reçoivent chaque message du jeu (étape W3).
 *
 * <p>Toutes les méthodes sont appelées par le <b>fil du jeu</b> : une arrivée
 * passe par la {@code GameLoop}, entre deux diffusions. Le nouvel arrivant reçoit
 * ainsi le dernier labyrinthe avant le moindre état de la partie.
 *
 * <p>En mode lampe, chacun reçoit l'image de son personnage (étape W9a).
 */
public class ClientSessions implements MessageSink {
	private final MessageCodec codec;
	/** Le personnage tenu par un joueur, {@code null} pour un spectateur. */
	private final UnaryOperator<String> characterOf;
	/** Les connexions et le nom du joueur de chacune. */
	private final Map<ClientConnection, String> connections = new LinkedHashMap<>();
	private TextMessage layout;

	public ClientSessions(MessageCodec codec, UnaryOperator<String> characterOf) {
		this.codec = codec;
		this.characterOf = characterOf;
	}

	void join(ClientConnection connection, ServerMessage.Welcome welcome) {
		connection.send(text(welcome));
		if (layout != null) {
			connection.send(layout);
		}
		connections.put(connection, welcome.playerName());
	}

	void leave(ClientConnection connection) {
		connections.remove(connection);
	}

	@Override
	public void send(ServerMessage message) {
		var isLayout = message instanceof ServerMessage.Layout;
		if (connections.isEmpty() && !isLayout) {
			return; // personne à qui envoyer : inutile d'écrire le JSON
		}
		var text = text(message);
		if (isLayout) {
			layout = text;
		}
		connections.keySet().forEach(connection -> connection.send(text));
	}

	@Override
	public void sendToEach(Function<String, ServerMessage> messageFor) {
		// chaque point de vue n'est écrit en JSON qu'une fois
		var texts = new HashMap<String, TextMessage>();
		connections.forEach((connection, player) -> connection
		        .send(texts.computeIfAbsent(characterOf.apply(player), character -> text(messageFor.apply(character)))));
	}

	@Override
	public void sendToCharacter(String character, ServerMessage message) {
		var text = text(message);
		connections.forEach((connection, player) -> {
			if (character.equals(characterOf.apply(player))) {
				connection.send(text);
			}
		});
	}

	/** Le message commun n'est écrit en JSON qu'une fois, quel que soit le nombre de navigateurs. */
	private TextMessage text(ServerMessage message) {
		return new TextMessage(codec.encode(message));
	}
}
