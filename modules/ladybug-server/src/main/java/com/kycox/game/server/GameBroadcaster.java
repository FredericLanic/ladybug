package com.kycox.game.server;

import java.util.List;

import org.springframework.context.event.EventListener;

import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.protocol.ServerMessage;

/**
 * Écoute chaque battement (pattern <b>Observer</b>, comme les vues du bureau) et
 * envoie les messages : le labyrinthe quand il change, puis l'état de la partie
 * (en mode lampe, un par point de vue).
 */
public class GameBroadcaster {
	private final MessageFactory messageFactory;
	private final List<MessageSink> sinks;
	private int sentLayoutVersion = -1;

	public GameBroadcaster(MessageFactory messageFactory, List<MessageSink> sinks) {
		this.messageFactory = messageFactory;
		this.sinks = List.copyOf(sinks);
	}

	@EventListener
	public void onBeat(EventGameModel event) {
		var snapshot = event.getSnapshot();
		if (snapshot.maze().layoutVersion() != sentLayoutVersion) {
			sentLayoutVersion = snapshot.maze().layoutVersion();
			send(messageFactory.layout(snapshot));
		}
		if (messageFactory.isVeiled(snapshot)) {
			sinks.forEach(sink -> sink.sendToEach(character -> messageFactory.frame(snapshot, character)));
		} else {
			send(messageFactory.frame(snapshot));
		}
	}

	private void send(ServerMessage message) {
		sinks.forEach(sink -> sink.send(message));
	}
}
