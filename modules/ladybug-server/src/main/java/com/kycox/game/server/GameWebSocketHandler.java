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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ProtocolException;
import com.kycox.game.protocol.RejectionReason;

/**
 * La liaison WebSocket (étape W3) : les connexions, leurs limites et la lecture
 * des messages, confiés à {@link ClientRequests}. Les méthodes tournent sur les
 * fils du réseau : elles ne touchent jamais au jeu directement.
 *
 * <p>Sans comptes (W5), chaque navigateur reçoit un nom provisoire
 * {@code joueur-N}.
 */
public class GameWebSocketHandler extends TextWebSocketHandler {
	private static final Logger logger = LoggerFactory.getLogger(GameWebSocketHandler.class);

	private final ClientRequests requests;
	private final MessageCodec codec;
	private final Executor sender;
	private final ConnectionLimits limits;
	private final Clock clock;
	private final Map<String, ConnectedClient> clients = new ConcurrentHashMap<>();

	public GameWebSocketHandler(GameRegistry games, MessageCodec codec, Executor sender) {
		this(games, codec, sender, ConnectionLimits.DEFAULT, Clock.systemUTC());
	}

	public GameWebSocketHandler(GameRegistry games, MessageCodec codec, Executor sender, ConnectionLimits limits,
	        Clock clock) {
		this.requests = new ClientRequests(games, limits.unknownCodes());
		this.codec = codec;
		this.sender = sender;
		this.limits = limits;
		this.clock = clock;
	}

	@Override
	public void afterConnectionEstablished(WebSocketSession session) {
		var connection = new ClientConnection(session, sender);
		if (clients.size() >= limits.maxConnections()) {
			logger.warn("Too many connections, refusing client {}", session.getId());
			connection.close(CloseStatus.SERVICE_OVERLOAD);
			return;
		}
		clients.put(session.getId(),
		        new ConnectedClient(connection, new MessageRate(clock, limits.messagesPerSecond()), codec));
	}

	@Override
	protected void handleTextMessage(WebSocketSession session, TextMessage message) {
		var client = clients.get(session.getId());
		if (client == null || client.isDismissed()) {
			return;
		}
		if (!client.mayStillSend()) {
			logger.warn("Client {} sends too many messages, disconnecting", session.getId());
			client.shutOut();
			return;
		}
		ClientMessage received;
		try {
			received = codec.decodeFromClient(message.getPayload());
		} catch (ProtocolException e) {
			// sans la pile d'erreur : un navigateur malveillant remplirait les journaux
			logger.warn("Unreadable message from client {}: {}", session.getId(), e.getMessage());
			client.dismiss(RejectionReason.UNREADABLE_MESSAGE);
			return;
		}
		requests.serve(client, received);
	}

	@Override
	public void handleTransportError(WebSocketSession session, Throwable exception) {
		logger.warn("Transport error with client {}", session.getId(), exception);
	}

	@Override
	public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
		var client = clients.remove(session.getId());
		if (client != null) {
			requests.disconnect(client);
		}
	}
}
