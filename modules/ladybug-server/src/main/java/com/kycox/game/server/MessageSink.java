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
}
