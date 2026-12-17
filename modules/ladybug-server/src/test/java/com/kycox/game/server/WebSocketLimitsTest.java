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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** Un message trop long coupe la connexion, sur le vrai serveur (étape W8c). */
@Timeout(60)
@Tag("integration")
class WebSocketLimitsTest {

	@TempDir
	private Path saveDirectory;

	@Test
	void aTooLongMessageClosesTheConnection() throws Exception {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0"); var client = HttpClient.newHttpClient()) {
			var address = URI.create("ws://localhost:" + context.getEnvironment().getProperty("local.server.port")
			        + WebSocketConfiguration.PATH);
			var closed = new CompletableFuture<Integer>();
			var socket = client.newWebSocketBuilder().buildAsync(address, new WebSocket.Listener() {
				@Override
				public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
					closed.complete(statusCode);
					return null;
				}
			}).get(5, TimeUnit.SECONDS);

			socket.sendText("x".repeat(WebSocketConfiguration.MAX_MESSAGE_SIZE + 1), true);

			// 1009 : message trop gros
			assertThat(closed.get(10, TimeUnit.SECONDS)).isEqualTo(1009);
		}
	}
}
