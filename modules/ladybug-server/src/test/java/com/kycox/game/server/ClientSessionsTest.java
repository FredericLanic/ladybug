package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.TextMessage;

import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ServerMessage;

/** Qui reçoit quoi, et dans quel ordre (étape W3). */
class ClientSessionsTest {
	private final MessageCodec codec = new MessageCodec();
	private final ClientSessions sessions = new ClientSessions(codec);
	private final ServerMessage.Welcome welcome = new ServerMessage.Welcome(1, "joueur-1");
	private final ServerMessage.Layout layout = new ServerMessage.Layout(0, 0, 0, null, List.of(), List.of());
	private final ServerMessage.Rejected other = new ServerMessage.Rejected("état");

	private List<ServerMessage> receivedBy(ClientConnection connection) {
		var texts = ArgumentCaptor.forClass(TextMessage.class);
		verify(connection, atLeast(0)).send(texts.capture());
		var received = new ArrayList<ServerMessage>();
		texts.getAllValues().forEach(text -> received.add(codec.decodeFromServer(text.getPayload())));
		return received;
	}

	@Test
	void aNewcomerGetsTheLastLayoutBeforeAnyState() {
		sessions.send(layout);
		var connection = mock(ClientConnection.class);

		sessions.join(connection, welcome);
		sessions.send(other);

		assertThat(receivedBy(connection)).containsExactly(welcome, layout, other);
	}

	@Test
	void beforeTheFirstBeatThereIsNoLayoutToGive() {
		var connection = mock(ClientConnection.class);

		sessions.join(connection, welcome);

		assertThat(receivedBy(connection)).containsExactly(welcome);
	}

	@Test
	void aPlayerWhoLeftReceivesNothingMore() {
		var connection = mock(ClientConnection.class);
		sessions.join(connection, welcome);

		sessions.leave(connection);
		sessions.send(other);

		assertThat(receivedBy(connection)).containsExactly(welcome);
	}

	@Test
	void nothingIsWrittenWhenNobodyListens() {
		var silent = mock(MessageCodec.class);
		when(silent.encode(any(ServerMessage.class))).thenReturn("{}");

		new ClientSessions(silent).send(other);

		verify(silent, never()).encode(any(ServerMessage.class));
	}
}
