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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kycox.game.client.AccessGate;
import com.kycox.game.client.AccessResult;
import com.kycox.game.client.GameTransport;
import com.kycox.game.client.OnlineSession;
import com.kycox.game.client.ServerAddress;
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** La connexion au serveur, avec un faux serveur : ni réseau ni écran. */
class OnlineConnectorTest {
	private static final ServerAddress SERVER = ServerAddress.of("https://ladybug.example.org");

	private final MessageCodec codec = new MessageCodec();
	private final AccessGate gate = mock(AccessGate.class);
	private final List<OnlineProgress> shown = new ArrayList<>();
	private final List<ClientMessage> asked = new ArrayList<>();
	private final Queue<Runnable> queued = new ArrayDeque<>();
	private boolean closed;
	private GameTransport.Listener listener;
	private Function<ClientMessage, List<ServerMessage>> server = this::cooperativeServer;
	private OnlineSettings settings = new OnlineSettings(Optional.of(SERVER), "secret");
	private TransportOpener opener = (address, cookie, theListener) -> {
		listener = theListener;
		return CompletableFuture.completedFuture(new FakeTransport());
	};

	/** Le serveur qui accepte tout : bonjour, puis la session demandée. */
	private List<ServerMessage> cooperativeServer(ClientMessage message) {
		return switch (message) {
		case ClientMessage.Hello hello -> List.of(new ServerMessage.Welcome(Protocol.VERSION, "joueur-1"));
		case ClientMessage.CreateSession create -> List.of(new ServerMessage.Welcome(Protocol.VERSION, "joueur-1"),
		        new ServerMessage.SessionCreated("K3M9"));
		case ClientMessage.JoinSession join -> List.of(new ServerMessage.Welcome(Protocol.VERSION, "joueur-1"));
		default -> List.of();
		};
	}

	private final class FakeTransport implements GameTransport {
		@Override
		public void send(String text) {
			var message = codec.decodeFromClient(text);
			asked.add(message);
			server.apply(message).forEach(answer -> listener.received(codec.encode(answer)));
		}

		@Override
		public void close() {
			closed = true;
		}
	}

	private OnlineConnector connector() {
		return new OnlineConnector(settings, gate, opener, Runnable::run, Runnable::run, task -> { }, Duration.ofMillis(300));
	}

	private void accessGranted() {
		when(gate.open(any(), any())).thenReturn(new AccessResult.Granted(Optional.of("cookie=1")));
	}

	@Test
	void withoutAnAddressNothingIsTried() {
		settings = new OnlineSettings(Optional.empty(), "");

		connector().connect(session -> session.joinSession("K3M9"), shown::add);

		assertThat(shown).containsExactly(OnlineProgress.NOT_CONFIGURED);
		assertThat(asked).isEmpty();
	}

	@ParameterizedTest
	@EnumSource(AccessResult.Reason.class)
	void aRefusedAccessCodeIsReported(AccessResult.Reason reason) {
		when(gate.open(any(), any())).thenReturn(new AccessResult.Refused(reason));

		connector().connect(session -> session.joinSession("K3M9"), shown::add);

		assertThat(shown).hasSize(1);
		assertThat(shown.get(0).isFailure()).isTrue();
		assertThat(asked).isEmpty();
	}

	@Test
	void theAccessCodeErrorsKeepTheirMeaning() {
		when(gate.open(any(), any())).thenReturn(new AccessResult.Refused(AccessResult.Reason.CODE_REQUIRED));
		connector().connect(session -> { }, shown::add);
		when(gate.open(any(), any())).thenReturn(new AccessResult.Refused(AccessResult.Reason.WRONG_CODE));
		connector().connect(session -> { }, shown::add);
		when(gate.open(any(), any())).thenReturn(new AccessResult.Refused(AccessResult.Reason.TOO_MANY_ATTEMPTS));
		connector().connect(session -> { }, shown::add);
		when(gate.open(any(), any())).thenReturn(new AccessResult.Refused(AccessResult.Reason.UNREACHABLE));
		connector().connect(session -> { }, shown::add);
		when(gate.open(any(), any())).thenReturn(new AccessResult.Refused(AccessResult.Reason.UNEXPECTED_ANSWER));
		connector().connect(session -> { }, shown::add);

		assertThat(shown).containsExactly(OnlineProgress.ACCESS_CODE_REQUIRED, OnlineProgress.WRONG_ACCESS_CODE,
		        OnlineProgress.TOO_MANY_ATTEMPTS,
		        OnlineProgress.UNREACHABLE, OnlineProgress.UNEXPECTED_ANSWER);
	}

	@Test
	void aLinkThatCannotBeOpenedIsUnreachable() {
		accessGranted();
		opener = (address, cookie, theListener) -> CompletableFuture.failedFuture(new IllegalStateException("non"));

		connector().connect(session -> { }, shown::add);

		assertThat(shown).containsExactly(OnlineProgress.UNREACHABLE);
	}

	@Test
	void aLinkThatNeverOpensIsUnreachableAfterThePatience() {
		accessGranted();
		opener = (address, cookie, theListener) -> new CompletableFuture<>();

		connector().connect(session -> { }, shown::add);

		assertThat(shown).containsExactly(OnlineProgress.UNREACHABLE);
	}

	@Test
	void theCookieOfTheAccessPageIsGivenToTheLink() {
		accessGranted();
		var cookies = new ArrayList<Optional<String>>();
		opener = (address, cookie, theListener) -> {
			cookies.add(cookie);
			listener = theListener;
			return CompletableFuture.completedFuture(new FakeTransport());
		};

		connector().connect(session -> session.joinSession("K3M9"), shown::add);

		assertThat(cookies).containsExactly(Optional.of("cookie=1"));
	}

	@Test
	void joiningASessionEndsConnected() {
		accessGranted();
		var connector = connector();

		connector.connect(session -> session.joinSession("k3m9"), shown::add);

		assertThat(shown).containsExactly(OnlineProgress.CONNECTED);
		assertThat(asked).anyMatch(message -> message instanceof ClientMessage.JoinSession join
		        && join.code().equals("K3M9"));
		assertThat(connector.session()).isPresent();
		assertThat(connector.session().get().place()).isEqualTo(OnlineSession.Place.SESSION);
		assertThat(closed).isFalse();
	}

	@Test
	void creatingASessionGivesItsCode() {
		accessGranted();
		var connector = connector();

		connector.connect(session -> session.createSession(1, new GameSettings(true, 3)), shown::add);

		assertThat(shown).containsExactly(OnlineProgress.CONNECTED);
		assertThat(connector.session().orElseThrow().code()).contains("K3M9");
	}

	@Test
	void anOutdatedGameIsToldToUpdate() {
		accessGranted();
		server = message -> List.of(new ServerMessage.Rejected(RejectionReason.OUTDATED_PAGE));

		connector().connect(session -> { }, shown::add);

		assertThat(shown).containsExactly(OnlineProgress.OUTDATED);
		assertThat(closed).isTrue();
	}

	@Test
	void aFullServerIsReported() {
		accessGranted();
		server = message -> message instanceof ClientMessage.CreateSession
		        ? List.of(new ServerMessage.Rejected(RejectionReason.SERVER_FULL))
		        : cooperativeServer(message);

		connector().connect(session -> session.createSession(1, new GameSettings(false, 1)), shown::add);

		assertThat(shown).containsExactly(OnlineProgress.SERVER_FULL);
		assertThat(closed).isTrue();
	}

	@Test
	void anUnknownSessionIsReported() {
		accessGranted();
		server = message -> message instanceof ClientMessage.JoinSession
		        ? List.of(new ServerMessage.Rejected(RejectionReason.UNKNOWN_SESSION))
		        : cooperativeServer(message);
		var connector = connector();

		connector.connect(session -> session.joinSession("ZZZZ"), shown::add);

		assertThat(shown).containsExactly(OnlineProgress.UNKNOWN_SESSION);
		assertThat(connector.session()).isEmpty();
		assertThat(closed).isTrue();
	}

	@Test
	void anyOtherRefusalIsAnUnexpectedAnswer() {
		accessGranted();
		server = message -> List.of(new ServerMessage.Rejected(RejectionReason.START_IMPOSSIBLE));

		connector().connect(session -> { }, shown::add);

		assertThat(shown).containsExactly(OnlineProgress.UNEXPECTED_ANSWER);
	}

	@Test
	void aSilentServerIsUnreachableAfterThePatience() {
		accessGranted();
		server = message -> List.of();

		connector().connect(session -> { }, shown::add);

		assertThat(shown).containsExactly(OnlineProgress.UNREACHABLE);
		assertThat(closed).isTrue();
	}

	@Test
	void aLinkCutDuringTheTalkIsUnreachable() {
		accessGranted();
		server = message -> {
			listener.lost();
			return List.of();
		};

		connector().connect(session -> { }, shown::add);

		assertThat(shown).containsExactly(OnlineProgress.UNREACHABLE);
	}

	@Test
	void anAbandonedConnectionShowsNothing() {
		accessGranted();
		var connector = new OnlineConnector(settings, gate, opener, Runnable::run, queued::add, task -> { }, Duration.ofMillis(300));

		connector.connect(session -> session.joinSession("K3M9"), shown::add);
		connector.cancel();
		queued.forEach(Runnable::run);

		assertThat(shown).isEmpty();
		assertThat(connector.session()).isEmpty();
	}

	@Test
	void aNewConnectionReplacesTheAbandonedOne() {
		accessGranted();
		var connector = new OnlineConnector(settings, gate, opener, Runnable::run, queued::add, task -> { }, Duration.ofMillis(300));

		connector.connect(session -> session.joinSession("AAAA"), shown::add);
		connector.connect(session -> session.joinSession("BBBB"), shown::add);
		queued.forEach(Runnable::run);

		assertThat(shown).containsExactly(OnlineProgress.CONNECTED);
	}

	/** « Retour » pendant le réveil du serveur : l'essai suivant ne doit pas attendre derrière l'ancien. */
	@Test
	void anAbandonedRequestDoesNotBlockTheNextOne() throws InterruptedException {
		var firstRequestSent = new CountDownLatch(1);
		var neverAnswered = new CountDownLatch(1);
		when(gate.open(any(), any())).thenAnswer(call -> {
			firstRequestSent.countDown();
			try {
				neverAnswered.await();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			return new AccessResult.Refused(AccessResult.Reason.UNREACHABLE);
		}).thenReturn(new AccessResult.Granted(Optional.of("cookie=1")));
		var progress = new LinkedBlockingQueue<OnlineProgress>();
		var worker = Executors.newSingleThreadExecutor();
		try {
			var connector = new OnlineConnector(settings, gate, opener, Runnable::run, worker, task -> { }, Duration.ofSeconds(2));
			connector.connect(session -> session.joinSession("AAAA"), progress::add);
			assertThat(firstRequestSent.await(2, TimeUnit.SECONDS)).isTrue();

			connector.cancel();
			connector.connect(session -> session.joinSession("BBBB"), progress::add);

			assertThat(progress.poll(2, TimeUnit.SECONDS)).isEqualTo(OnlineProgress.CONNECTED);
		} finally {
			worker.shutdownNow();
		}
	}

	/** L'annonce du serveur lent part pendant la demande : ici, avant que la page d'accès ne réponde. */
	@Test
	void aSlowServerIsAnnouncedAsWakingUp() {
		accessGranted();
		var connector = new OnlineConnector(settings, gate, opener, Runnable::run, Runnable::run, Runnable::run,
		        Duration.ofMillis(300));

		connector.connect(session -> session.joinSession("K3M9"), shown::add);

		assertThat(shown).containsExactly(OnlineProgress.WAKING_UP, OnlineProgress.CONNECTED);
		assertThat(OnlineProgress.WAKING_UP.isFailure()).isFalse();
	}

	@Test
	void aServerThatHasAnsweredIsNotAnnouncedAsWakingUp() {
		accessGranted();
		var later = new ArrayList<Runnable>();
		var connector = new OnlineConnector(settings, gate, opener, Runnable::run, Runnable::run, later::add,
		        Duration.ofMillis(300));

		connector.connect(session -> session.joinSession("K3M9"), shown::add);
		later.forEach(Runnable::run);

		assertThat(shown).containsExactly(OnlineProgress.CONNECTED);
	}

	/** Une liaison qui s'ouvre après que le joueur a abandonné ne reste pas ouverte. */
	@Test
	void aLinkThatOpensTooLateIsClosed() {
		accessGranted();
		var opening = new CompletableFuture<GameTransport>();
		opener = (address, cookie, theListener) -> opening;
		connector().connect(session -> { }, shown::add);

		opening.complete(new FakeTransport());

		assertThat(closed).isTrue();
	}

	@Test
	void anUnexpectedFailureDoesNotStopTheNextConnection() {
		when(gate.open(any(), any())).thenThrow(new IllegalStateException("boum"))
		        .thenReturn(new AccessResult.Granted(Optional.of("cookie=1")));
		var connector = connector();

		connector.connect(session -> session.joinSession("AAAA"), shown::add);
		connector.connect(session -> session.joinSession("BBBB"), shown::add);

		assertThat(shown).containsExactly(OnlineProgress.CONNECTED);
	}

	@Test
	void cancelLeavesTheSession() {
		accessGranted();
		var connector = connector();
		connector.connect(session -> session.joinSession("K3M9"), shown::add);

		connector.cancel();

		assertThat(closed).isTrue();
		assertThat(connector.session()).isEmpty();
	}

	@Test
	void cancelWithoutAnyConnectionDoesNothing() {
		connector().cancel();

		assertThat(closed).isFalse();
	}
}
