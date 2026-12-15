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
	private final ClientSessions sessions = new ClientSessions(codec, player -> null);
	private final ServerMessage.Welcome welcome = new ServerMessage.Welcome(1, "joueur-1");
	private final ServerMessage.Layout layout = new ServerMessage.Layout(0, 0, 0, null, List.of(), List.of());
	private final ServerMessage.SessionCreated other = new ServerMessage.SessionCreated("état");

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
	void eachPlayerGetsTheViewOfTheCharacter() {
		var lamps = new ClientSessions(codec, player -> player.startsWith("joueur") ? "Ladybug" : null);
		var first = mock(ClientConnection.class);
		var second = mock(ClientConnection.class);
		var watcher = mock(ClientConnection.class);
		lamps.join(first, welcome);
		lamps.join(second, new ServerMessage.Welcome(1, "joueur-2"));
		lamps.join(watcher, new ServerMessage.Welcome(1, "curieux"));
		var written = new ArrayList<String>();

		lamps.sendToEach(character -> {
			written.add(character);
			return new ServerMessage.SessionCreated("vue de " + character);
		});

		assertThat(written).containsExactlyInAnyOrder("Ladybug", null);
		assertThat(receivedBy(second)).contains(new ServerMessage.SessionCreated("vue de Ladybug"));
		assertThat(receivedBy(watcher)).contains(new ServerMessage.SessionCreated("vue de null"));
	}

	@Test
	void aSimpleSinkGivesTheSpectatorView() {
		var sent = new ArrayList<ServerMessage>();
		MessageSink sink = sent::add;

		sink.sendToEach(character -> new ServerMessage.SessionCreated("vue de " + character));

		assertThat(sent).containsExactly(new ServerMessage.SessionCreated("vue de null"));
	}

	@Test
	void nothingIsWrittenWhenNobodyListens() {
		var silent = mock(MessageCodec.class);
		when(silent.encode(any(ServerMessage.class))).thenReturn("{}");

		new ClientSessions(silent, player -> null).send(other);

		verify(silent, never()).encode(any(ServerMessage.class));
	}

	@Test
	void aMessageForACharacterReachesOnlyThePlayerWhoHoldsIt() {
		var named = new ClientSessions(codec, player -> player.startsWith("joueur") ? "Krok" : null);
		var holder = mock(ClientConnection.class);
		var watcher = mock(ClientConnection.class);
		named.join(holder, welcome);
		named.join(watcher, new ServerMessage.Welcome(1, "curieux"));

		named.sendToCharacter("Krok", other);
		named.sendToCharacter("Fizz", layout);

		assertThat(receivedBy(holder)).contains(other).doesNotContain(layout);
		assertThat(receivedBy(watcher)).doesNotContain(other).doesNotContain(layout);
	}

	@Test
	void aSimpleSinkIgnoresAMessageForACharacter() {
		var sent = new ArrayList<ServerMessage>();
		MessageSink sink = sent::add;

		sink.sendToCharacter("Krok", other);

		assertThat(sent).isEmpty();
	}
}
