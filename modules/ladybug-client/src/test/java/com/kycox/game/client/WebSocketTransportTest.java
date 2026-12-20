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
package com.kycox.game.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

class WebSocketTransportTest {

	private final List<String> received = new ArrayList<>();
	private int losses;
	private final HttpClient http = mock(HttpClient.class);
	private final WebSocket.Builder builder = mock(WebSocket.Builder.class);
	private final WebSocket socket = mock(WebSocket.class);
	private GameTransport transport;
	private WebSocket.Listener network;

	@BeforeEach
	void connect() {
		when(http.newWebSocketBuilder()).thenReturn(builder);
		when(builder.connectTimeout(any())).thenReturn(builder);
		when(builder.buildAsync(any(), any())).thenReturn(CompletableFuture.completedFuture(socket));
		when(socket.sendClose(anyInt(), any())).thenReturn(CompletableFuture.completedFuture(socket));
		var listener = new GameTransport.Listener() {
			@Override
			public void received(String text) {
				received.add(text);
			}

			@Override
			public void lost() {
				losses++;
			}
		};
		transport = WebSocketTransport.connect(http, ServerAddress.of("jeu.exemple.fr"), Optional.of("c=1"),
		        Duration.ofSeconds(5), listener).join();
		var captured = ArgumentCaptor.forClass(WebSocket.Listener.class);
		verify(builder).buildAsync(any(URI.class), captured.capture());
		network = captured.getValue();
	}

	@Test
	void theCookieGoesWithTheHandshake() {
		verify(builder).header("Cookie", "c=1");
	}

	@Test
	void aMessageCutInPiecesArrivesWhole() {
		network.onText(socket, "{\"a\":", false);
		assertThat(received).isEmpty();

		network.onText(socket, "1}", true);
		network.onText(socket, "{}", true);

		assertThat(received).containsExactly("{\"a\":1}", "{}");
		verify(socket, times(3)).request(1);
	}

	@Test
	void aMessageWaitsForThePreviousOneToBeSent() {
		var first = new CompletableFuture<WebSocket>();
		when(socket.sendText(any(), anyBoolean())).thenReturn(first, CompletableFuture.completedFuture(socket));

		transport.send("un");
		transport.send("deux");
		verify(socket, never()).sendText("deux", true);

		first.complete(socket);
		verify(socket).sendText("deux", true);
	}

	@Test
	void aFailedSendIsALossReportedOnce() {
		when(socket.sendText(any(), anyBoolean())).thenReturn(CompletableFuture.failedFuture(new IOException()));

		transport.send("un");
		network.onError(socket, new IOException());
		network.onClose(socket, 1006, "");

		assertThat(losses).isEqualTo(1);
		verify(socket).abort();
	}

	@Test
	void theServerClosingIsALoss() {
		network.onClose(socket, WebSocket.NORMAL_CLOSURE, "");

		assertThat(losses).isEqualTo(1);
	}

	@Test
	void ourOwnClosingIsNotALoss() {
		transport.close();
		transport.close();
		network.onClose(socket, WebSocket.NORMAL_CLOSURE, "");

		assertThat(losses).isZero();
		verify(socket).sendClose(WebSocket.NORMAL_CLOSURE, "");
	}
}
