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
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.TextMessage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.protocol.ServerMessage.Frame;

/** Image complète ou image en différence, selon ce que chaque navigateur a déjà reçu (étape W10). */
class ClientSessionsDeltaTest {
	private final ObjectMapper mapper = new ObjectMapper();
	private final ClientSessions sessions = new ClientSessions(new MessageCodec(), player -> null);
	private final ServerMessage.Welcome welcome = new ServerMessage.Welcome(1, "joueur-1");

	private List<JsonNode> receivedBy(ClientConnection connection) throws Exception {
		var texts = ArgumentCaptor.forClass(TextMessage.class);
		verify(connection, atLeast(0)).send(texts.capture());
		var received = new ArrayList<JsonNode>();
		for (var text : texts.getAllValues()) {
			received.add(mapper.readTree(text.getPayload()));
		}
		return received;
	}

	private static List<String> types(List<JsonNode> messages) {
		return messages.stream().map(message -> message.get("type").asText()).toList();
	}

	private static Frame frame(int score) {
		return FrameDifferTest.frame(score, List.of(), List.of());
	}

	@Test
	void theFirstFrameIsWholeThenOnlyWhatChanged() throws Exception {
		var connection = mock(ClientConnection.class);
		sessions.join(connection, welcome);

		sessions.send(frame(100));
		sessions.send(frame(200));

		var received = receivedBy(connection);
		assertThat(types(received)).containsExactly("welcome", "frame", "frameDelta");
		assertThat(received.get(2).get("score").asInt()).isEqualTo(200);
		assertThat(received.get(2).has("status")).isFalse();
	}

	@Test
	void aNewcomerGetsAWholeFrameWhileOthersKeepTheirDeltas() throws Exception {
		var old = mock(ClientConnection.class);
		var newcomer = mock(ClientConnection.class);
		sessions.join(old, welcome);
		sessions.send(frame(100));
		sessions.join(newcomer, new ServerMessage.Welcome(1, "joueur-2"));

		sessions.send(frame(200));

		assertThat(types(receivedBy(old))).containsExactly("welcome", "frame", "frameDelta");
		assertThat(types(receivedBy(newcomer))).containsExactly("welcome", "frame");
	}

	@Test
	void aNewLayoutMakesTheNextFrameWhole() throws Exception {
		var connection = mock(ClientConnection.class);
		sessions.join(connection, welcome);
		sessions.send(frame(100));

		sessions.send(new ServerMessage.Layout(3, 0, 0, null, List.of(), List.of()));
		sessions.send(frame(200));

		assertThat(types(receivedBy(connection))).containsExactly("welcome", "frame", "layout", "frame");
	}

	@Test
	void aWholeFrameIsSentAgainEveryFiftyFrames() throws Exception {
		var connection = mock(ClientConnection.class);
		sessions.join(connection, welcome);

		for (var score = 0; score < ClientSessions.FULL_FRAME_EVERY + 1; score++) {
			sessions.send(frame(score));
		}

		var frames = types(receivedBy(connection)).stream().skip(1).toList();
		assertThat(frames).hasSize(ClientSessions.FULL_FRAME_EVERY + 1);
		assertThat(frames.indexOf("frame")).isZero();
		assertThat(frames.subList(1, ClientSessions.FULL_FRAME_EVERY)).containsOnly("frameDelta");
		assertThat(frames.get(ClientSessions.FULL_FRAME_EVERY)).isEqualTo("frame");
	}

	@Test
	void aFrameOfAnotherLayoutIsWhole() throws Exception {
		var connection = mock(ClientConnection.class);
		sessions.join(connection, welcome);
		sessions.send(frame(100));

		sessions.send(new Frame(3, frame(0).status(), 1, 100, 1, List.of(), List.of(), List.of(), List.of(), false,
		        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()));

		assertThat(types(receivedBy(connection))).containsExactly("welcome", "frame", "frame");
	}

	@Test
	void eachPointOfViewHasItsOwnBaseline() throws Exception {
		var lamps = new ClientSessions(new MessageCodec(), player -> "joueur-1".equals(player) ? "Ladybug" : null);
		var holder = mock(ClientConnection.class);
		var watcher = mock(ClientConnection.class);
		lamps.join(holder, welcome);
		lamps.join(watcher, new ServerMessage.Welcome(1, "curieux"));

		lamps.sendToEach(character -> frame(character == null ? 1 : 2));
		lamps.sendToEach(character -> frame(character == null ? 10 : 20));

		assertThat(types(receivedBy(holder))).containsExactly("welcome", "frame", "frameDelta");
		assertThat(receivedBy(holder).get(2).get("score").asInt()).isEqualTo(20);
		assertThat(receivedBy(watcher).get(2).get("score").asInt()).isEqualTo(10);
	}

	@Test
	void aPlayerWhoLeftAndComesBackGetsAWholeFrame() throws Exception {
		var connection = mock(ClientConnection.class);
		sessions.join(connection, welcome);
		sessions.send(frame(100));
		sessions.leave(connection);

		sessions.join(connection, welcome);
		sessions.send(frame(200));

		assertThat(types(receivedBy(connection))).containsExactly("welcome", "frame", "welcome", "frame");
	}

	@Test
	void theSameDeltaIsWrittenOnlyOnceForSeveralBrowsers() {
		var codec = org.mockito.Mockito.spy(new MessageCodec());
		var shared = new ClientSessions(codec, player -> null);
		shared.join(mock(ClientConnection.class), welcome);
		shared.join(mock(ClientConnection.class), new ServerMessage.Welcome(1, "joueur-2"));
		shared.send(frame(100));

		shared.send(frame(200));

		verify(codec, org.mockito.Mockito.times(1)).encode(any(ServerMessage.FrameDelta.class));
	}
}
