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

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;

import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;

/** Ce que le serveur sait d'un navigateur connecté, et comment il lui répond. */
final class ConnectedClient {
	private final ClientConnection connection;
	private final MessageRate rate;
	private final MessageCodec codec;
	private final AtomicInteger unknownCodes = new AtomicInteger();
	private volatile String name;
	private volatile GameSession game;
	private volatile boolean dismissed;

	ConnectedClient(ClientConnection connection, MessageRate rate, MessageCodec codec) {
		this.connection = connection;
		this.rate = rate;
		this.codec = codec;
	}

	ClientConnection connection() {
		return connection;
	}

	/** Le nom donné au bonjour ; {@code null} avant. */
	String name() {
		return name;
	}

	void nameAs(String newName) {
		name = newName;
	}

	boolean isGreeted() {
		return name != null;
	}

	/** La partie suivie ; {@code null} avant le bonjour. */
	GameSession game() {
		return game;
	}

	void enter(GameSession newGame) {
		game = newGame;
	}

	/** Vrai quand la connexion a été refusée : ses messages ne comptent plus. */
	boolean isDismissed() {
		return dismissed;
	}

	/** Compte ce message ; faux quand le navigateur en envoie trop. */
	boolean mayStillSend() {
		return rate.allow();
	}

	/** @return le nombre de codes de session inconnus essayés, celui-ci compris */
	int countUnknownCode() {
		return unknownCodes.incrementAndGet();
	}

	void send(ServerMessage message) {
		connection.send(new TextMessage(codec.encode(message)));
	}

	/** Une demande refusée : le joueur reste connecté. */
	void refuse(RejectionReason reason) {
		send(new ServerMessage.Rejected(reason));
	}

	/** Ce que la salle appelle quand elle refuse une demande. */
	Runnable refusal(RejectionReason reason) {
		return () -> refuse(reason);
	}

	/** Une connexion refusée : le motif, puis la fermeture. */
	void dismiss(RejectionReason reason) {
		refuse(reason);
		shutOut();
	}

	void shutOut() {
		dismissed = true;
		connection.close(CloseStatus.POLICY_VIOLATION);
	}
}
