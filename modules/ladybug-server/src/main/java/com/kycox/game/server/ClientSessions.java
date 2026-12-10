package com.kycox.game.server;

import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.web.socket.TextMessage;

import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ServerMessage;

/**
 * Les navigateurs accueillis, qui reçoivent chaque message du jeu (étape W3).
 *
 * <p>Toutes les méthodes sont appelées par le <b>fil du jeu</b> : une arrivée
 * passe par la {@code GameLoop}, entre deux diffusions. Le nouvel arrivant reçoit
 * ainsi le dernier labyrinthe avant le moindre état de la partie.
 */
public class ClientSessions implements MessageSink {
	private final MessageCodec codec;
	private final Set<ClientConnection> connections = new LinkedHashSet<>();
	private TextMessage layout;

	public ClientSessions(MessageCodec codec) {
		this.codec = codec;
	}

	void join(ClientConnection connection, ServerMessage.Welcome welcome) {
		connection.send(text(welcome));
		if (layout != null) {
			connection.send(layout);
		}
		connections.add(connection);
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
		connections.forEach(connection -> connection.send(text));
	}

	/** Le message n'est écrit en JSON qu'une fois, quel que soit le nombre de navigateurs. */
	private TextMessage text(ServerMessage message) {
		return new TextMessage(codec.encode(message));
	}
}
