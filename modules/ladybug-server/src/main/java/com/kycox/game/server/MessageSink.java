package com.kycox.game.server;

import com.kycox.game.protocol.ServerMessage;

/** Ce qui envoie un message à tous les navigateurs ; le WebSocket l'implémentera (W3). */
@FunctionalInterface
public interface MessageSink {
	void send(ServerMessage message);
}
