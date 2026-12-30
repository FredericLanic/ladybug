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
package com.kycox.game.online;

import com.kycox.game.client.AccessGate;
import com.kycox.game.client.AccessResult;
import com.kycox.game.client.GameTransport;
import com.kycox.game.client.OnlineSession;
import com.kycox.game.client.ServerAddress;
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.protocol.RejectionReason;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Se connecte au serveur sans toucher à l'écran : donne le code d'accès, ouvre la liaison,
 * dit bonjour, puis demande la session. Tout se passe sur un fil de travail ; l'avancement
 * est annoncé sur le fil de l'affichage.
 *
 * <p>Un seul fil lit les messages du serveur à la fois : celui de la connexion, jusqu'à ce
 * que la session soit entrée ; ensuite c'est à la partie de les lire.
 */
public class OnlineConnector {
	private static final Duration POLL = Duration.ofMillis(20);
	private static final Logger logger = LoggerFactory.getLogger(OnlineConnector.class);

	private final OnlineSettings settings;
	private final AccessGate gate;
	private final TransportOpener opener;
	private final DisplayThread display;
	private final Executor worker;
	private final Executor whenSlow;
	private final Duration patience;
	private final AtomicInteger attempt = new AtomicInteger();
	private final AtomicReference<OnlineSession> entered = new AtomicReference<>();
	private volatile OnlineSession current;
	private volatile FutureTask<Void> pending;

	/**
	 * @param worker   où tourne la connexion, qui bloque
	 * @param whenSlow lance plus tard l'annonce d'un serveur long à répondre
	 * @param patience le temps laissé au serveur pour répondre à chaque étape (un serveur
	 *                 endormi met plus d'une minute à se réveiller)
	 */
	public OnlineConnector(OnlineSettings settings, AccessGate gate, TransportOpener opener, DisplayThread display,
	        Executor worker, Executor whenSlow, Duration patience) {
		this.settings = settings;
		this.gate = gate;
		this.opener = opener;
		this.display = display;
		this.worker = worker;
		this.whenSlow = whenSlow;
		this.patience = patience;
	}

	/**
	 * Lance une connexion ; une connexion encore en cours est abandonnée.
	 *
	 * @param enterSession la demande de session à faire une fois dit bonjour (créer ou rejoindre)
	 * @param progress     prévenu de l'avancement, sur le fil de l'affichage
	 */
	public void connect(Consumer<OnlineSession> enterSession, Consumer<OnlineProgress> progress) {
		var mine = attempt.incrementAndGet();
		abandonPending();
		entered.set(null);
		pending = new Attempt(() -> {
			var result = run(mine, enterSession, progress);
			announce(mine, result, progress);
		});
		worker.execute(pending);
	}

	/** Abandonne la connexion en cours, ou quitte la session. */
	public void cancel() {
		attempt.incrementAndGet();
		abandonPending();
		entered.set(null);
		var session = current;
		if (session != null) {
			session.disconnect();
		}
	}

	/** @return la session une fois entrée ; à partir de là elle appartient à la partie */
	public Optional<OnlineSession> session() {
		return Optional.ofNullable(entered.get());
	}

	/** Interrompt l'essai en cours : sinon le suivant attendrait qu'il ait fini avec le serveur. */
	private void abandonPending() {
		var task = pending;
		if (task != null) {
			task.cancel(true);
		}
	}

	private void announce(int mine, OnlineProgress result, Consumer<OnlineProgress> progress) {
		if (mine == attempt.get()) {
			display.execute(() -> progress.accept(result));
		}
	}

	/** Donne le code d'accès ; si la réponse tarde, annonce que le serveur se réveille. */
	private AccessResult openGate(int mine, ServerAddress server, Consumer<OnlineProgress> progress) {
		var answered = new AtomicBoolean();
		whenSlow.execute(() -> display.execute(() -> {
			if (!answered.get() && mine == attempt.get()) {
				progress.accept(OnlineProgress.WAKING_UP);
			}
		}));
		var access = gate.open(server, settings.accessCode());
		answered.set(true);
		return access;
	}

	private OnlineProgress run(int mine, Consumer<OnlineSession> enterSession, Consumer<OnlineProgress> progress) {
		var server = settings.server();
		if (server.isEmpty()) {
			return OnlineProgress.NOT_CONFIGURED;
		}
		var access = openGate(mine, server.get(), progress);
		if (access instanceof AccessResult.Refused refused) {
			return progressOf(refused.reason());
		}
		var session = new OnlineSession(server.get());
		var link = openLink(server.get(), ((AccessResult.Granted) access).cookie(), session);
		if (link.isEmpty()) {
			return OnlineProgress.UNREACHABLE;
		}
		current = session;
		session.start(link.get());
		var result = talk(mine, session, enterSession);
		if (result != OnlineProgress.CONNECTED) {
			session.disconnect();
		}
		return result;
	}

	/** La liaison, si elle s'ouvre à temps ; ouverte trop tard, elle est aussitôt refermée. */
	private Optional<GameTransport> openLink(ServerAddress server, Optional<String> cookie, OnlineSession session) {
		var opening = opener.open(server, cookie, session);
		try {
			return Optional.of(opening.get(patience.toMillis(), TimeUnit.MILLISECONDS));
		} catch (ExecutionException | TimeoutException e) {
			opening.thenAccept(GameTransport::close);
		} catch (InterruptedException e) {
			opening.thenAccept(GameTransport::close);
			Thread.currentThread().interrupt();
		}
		return Optional.empty();
	}

	private OnlineProgress talk(int mine, OnlineSession session, Consumer<OnlineSession> enterSession) {
		var greeted = await(mine, session, () -> session.place() != OnlineSession.Place.CONNECTING);
		if (greeted != OnlineProgress.CONNECTED) {
			return greeted;
		}
		enterSession.accept(session);
		var entering = await(mine, session, () -> session.place() == OnlineSession.Place.SESSION);
		if (entering == OnlineProgress.CONNECTED && mine == attempt.get()) {
			entered.set(session);
		}
		return entering;
	}

	/** Lit les messages jusqu'à ce que {@code reached} soit vrai, qu'un refus arrive ou que le temps passe. */
	private OnlineProgress await(int mine, OnlineSession session, BooleanSupplier reached) {
		var deadline = System.nanoTime() + patience.toNanos();
		while (System.nanoTime() < deadline) {
			session.drain();
			var rejection = session.rejection();
			if (rejection.isPresent()) {
				return progressOf(rejection.get());
			}
			if (mine != attempt.get()) {
				return OnlineProgress.UNREACHABLE; // abandonnée : la réponse ne sera pas montrée
			}
			if (reached.getAsBoolean()) {
				return OnlineProgress.CONNECTED;
			}
			if (session.isLost()) {
				return OnlineProgress.UNREACHABLE;
			}
			pause();
		}
		return OnlineProgress.UNREACHABLE;
	}

	private static void pause() {
		try {
			Thread.sleep(POLL.toMillis());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/** Une connexion en cours ; son échec imprévu est noté, et non avalé. */
	private static final class Attempt extends FutureTask<Void> {
		private Attempt(Runnable connection) {
			super(connection, null);
		}

		@Override
		protected void setException(Throwable failure) {
			super.setException(failure);
			logger.error("The connection to the server failed", failure);
		}
	}

	private static OnlineProgress progressOf(AccessResult.Reason reason) {
		return switch (reason) {
		case CODE_REQUIRED -> OnlineProgress.ACCESS_CODE_REQUIRED;
		case WRONG_CODE -> OnlineProgress.WRONG_ACCESS_CODE;
		case TOO_MANY_ATTEMPTS -> OnlineProgress.TOO_MANY_ATTEMPTS;
		case UNREACHABLE -> OnlineProgress.UNREACHABLE;
		case UNEXPECTED_ANSWER -> OnlineProgress.UNEXPECTED_ANSWER;
		};
	}

	private static OnlineProgress progressOf(RejectionReason reason) {
		return switch (reason) {
		case OUTDATED_PAGE -> OnlineProgress.OUTDATED;
		case SERVER_FULL -> OnlineProgress.SERVER_FULL;
		case UNKNOWN_SESSION -> OnlineProgress.UNKNOWN_SESSION;
		default -> OnlineProgress.UNEXPECTED_ANSWER;
		};
	}
}
