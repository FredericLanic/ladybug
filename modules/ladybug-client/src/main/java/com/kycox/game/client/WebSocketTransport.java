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

import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * La liaison par WebSocket. Java refuse un envoi tant que le précédent n'est pas parti :
 * les envois sont donc mis à la file.
 */
public final class WebSocketTransport implements GameTransport, WebSocket.Listener {

	private final Listener listener;
	private final StringBuilder parts = new StringBuilder();
	private final AtomicBoolean over = new AtomicBoolean();
	private CompletableFuture<Void> queue = CompletableFuture.completedFuture(null);
	private WebSocket socket;

	private WebSocketTransport(Listener listener) {
		this.listener = listener;
	}

	/**
	 * @return la liaison ouverte ; en échec si le serveur ne répond pas ou refuse (cookie
	 *         absent ou périmé)
	 */
	public static CompletableFuture<GameTransport> connect(HttpClient http, ServerAddress server,
	        Optional<String> cookie, Duration timeout, Listener listener) {
		var transport = new WebSocketTransport(listener);
		var builder = http.newWebSocketBuilder().connectTimeout(timeout);
		cookie.ifPresent(value -> builder.header("Cookie", value));
		return builder.buildAsync(server.gameSocket(), transport).thenApply(transport::openedOn);
	}

	private synchronized GameTransport openedOn(WebSocket opened) {
		socket = opened;
		return this;
	}

	@Override
	public synchronized void send(String text) {
		enqueue(() -> socket.sendText(text, true));
	}

	@Override
	public synchronized void close() {
		if (over.compareAndSet(false, true)) {
			enqueue(() -> socket.sendClose(WebSocket.NORMAL_CLOSURE, ""));
		}
	}

	private void enqueue(Supplier<CompletableFuture<WebSocket>> sending) {
		queue = queue.thenCompose(previous -> sending.get()).handle((sent, failure) -> {
			if (failure != null) {
				socket.abort(); // après un envoi raté, close() ne fermerait plus rien
				reportLoss();
			}
			return null;
		});
	}

	@Override
	public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
		parts.append(data);
		if (last) {
			listener.received(parts.toString());
			parts.setLength(0);
		}
		webSocket.request(1);
		return null;
	}

	@Override
	public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
		reportLoss();
		return null;
	}

	@Override
	public void onError(WebSocket webSocket, Throwable error) {
		reportLoss();
	}

	private void reportLoss() {
		if (over.compareAndSet(false, true)) {
			listener.lost();
		}
	}
}
