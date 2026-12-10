package com.kycox.game.server;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * La connexion d'un navigateur, avec sa file d'envoi (étape W3).
 *
 * <p>Envoyer à un navigateur lent peut bloquer longtemps : le fil du jeu ne fait
 * donc que déposer le message dans la file, et un autre fil la vide (pattern
 * <b>Producteur / consommateur</b>). Un seul fil à la fois écrit dans la
 * connexion, dans l'ordre des dépôts. Un navigateur qui prend trop de retard est
 * déconnecté.
 */
class ClientConnection {
	/** Messages en attente au plus : quatre secondes de jeu. */
	static final int MAX_PENDING = 100;

	private static final Logger logger = LoggerFactory.getLogger(ClientConnection.class);

	private final WebSocketSession session;
	private final Executor executor;
	private final BlockingQueue<Delivery> pending = new LinkedBlockingQueue<>(MAX_PENDING);
	private final AtomicBoolean sending = new AtomicBoolean();
	private volatile boolean broken;

	ClientConnection(WebSocketSession session, Executor executor) {
		this.session = session;
		this.executor = executor;
	}

	/** Dépose un message ; appelable depuis n'importe quel fil, ne bloque jamais. */
	void send(TextMessage message) {
		add(target -> target.sendMessage(message));
	}

	/** Ferme la connexion une fois les messages déjà déposés partis. */
	void close(CloseStatus status) {
		add(target -> target.close(status));
	}

	private void add(Delivery delivery) {
		if (broken) {
			return;
		}
		if (!pending.offer(delivery)) {
			logger.warn("Client {} is too slow, disconnecting", session.getId());
			abandon(CloseStatus.SESSION_NOT_RELIABLE);
			return;
		}
		if (sending.compareAndSet(false, true)) {
			executor.execute(this::drain);
		}
	}

	private void drain() {
		do {
			for (var delivery = pending.poll(); delivery != null; delivery = pending.poll()) {
				deliver(delivery);
			}
			sending.set(false);
			// un message déposé juste avant de rendre la main ne reste pas en plan
		} while (!pending.isEmpty() && sending.compareAndSet(false, true));
	}

	private void deliver(Delivery delivery) {
		try {
			if (session.isOpen()) {
				delivery.to(session);
			}
		} catch (IOException | RuntimeException e) {
			logger.warn("Cannot send to client {}", session.getId(), e);
			abandon(CloseStatus.SERVER_ERROR);
		}
	}

	/** Oublie ce qui restait à envoyer et ferme, sur un autre fil que l'appelant. */
	private void abandon(CloseStatus status) {
		broken = true;
		pending.clear();
		executor.execute(() -> {
			try {
				session.close(status);
			} catch (IOException | RuntimeException e) {
				logger.warn("Cannot close client {}", session.getId(), e);
			}
		});
	}

	/** Une écriture dans la connexion. */
	@FunctionalInterface
	private interface Delivery {
		void to(WebSocketSession target) throws IOException;
	}
}
