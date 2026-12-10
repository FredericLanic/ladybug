package com.kycox.game.server;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Queue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/** La file d'envoi d'un navigateur ; les fils d'envoi sont joués à la main (étape W3). */
class ClientConnectionTest {
	private final WebSocketSession session = mock(WebSocketSession.class);
	private final Queue<Runnable> tasks = new ArrayDeque<>();
	private final ClientConnection connection = new ClientConnection(session, tasks::add);
	private final TextMessage first = new TextMessage("1");
	private final TextMessage second = new TextMessage("2");

	@BeforeEach
	void theSessionIsOpen() {
		when(session.isOpen()).thenReturn(true);
	}

	private void runSender() {
		while (!tasks.isEmpty()) {
			tasks.poll().run();
		}
	}

	@Test
	void nothingIsWrittenOnTheCallingThreadThenEverythingGoesInOrder() throws IOException {
		connection.send(first);
		connection.send(second);
		connection.close(CloseStatus.NORMAL);
		verify(session, never()).sendMessage(any());

		runSender();

		var order = inOrder(session);
		order.verify(session).sendMessage(first);
		order.verify(session).sendMessage(second);
		order.verify(session).close(CloseStatus.NORMAL);
	}

	@Test
	void aClosedSessionReceivesNothing() throws IOException {
		when(session.isOpen()).thenReturn(false);

		connection.send(first);
		runSender();

		verify(session, never()).sendMessage(any());
	}

	@Test
	void aClientTooFarBehindIsDisconnected() throws IOException {
		for (var i = 0; i <= ClientConnection.MAX_PENDING; i++) {
			connection.send(first);
		}
		connection.send(second);
		runSender();

		verify(session).close(CloseStatus.SESSION_NOT_RELIABLE);
		verify(session, never()).sendMessage(any());
	}

	@Test
	void aFailedWriteClosesTheConnection() throws IOException {
		doThrow(new IOException("cut")).when(session).sendMessage(first);

		connection.send(first);
		connection.send(second);
		runSender();

		verify(session).close(CloseStatus.SERVER_ERROR);
		verify(session, never()).sendMessage(second);
	}

	@Test
	void aFailedCloseIsOnlyLogged() throws IOException {
		doThrow(new IllegalStateException("gone")).when(session).sendMessage(first);
		doThrow(new IOException("cut")).when(session).close(CloseStatus.SERVER_ERROR);

		connection.send(first);
		runSender();

		verify(session).close(CloseStatus.SERVER_ERROR);
	}
}
