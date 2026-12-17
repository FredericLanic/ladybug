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
package com.kycox.game.server.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.WebSocket;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.server.ServerApplicationStarter;

/** Le code d'accès sur le vrai serveur : la poignée de main WebSocket passe aussi par le filtre. */
@Timeout(60)
@Tag("integration")
class AccessServerTest {

	@TempDir
	private Path saveDirectory;

	@Test
	void theWebSocketOpensOnlyWithTheCookie() throws Exception {
		try (var context = ServerApplicationStarter.start("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0", "--ladybug.access.code=coccinelle-42");
		        var client = HttpClient.newHttpClient()) {
			var host = "localhost:" + context.getEnvironment().getProperty("local.server.port");
			var game = URI.create("ws://" + host + "/game");

			assertThatThrownBy(() -> open(client.newWebSocketBuilder(), game)).hasMessageContaining("401");

			var login = HttpRequest.newBuilder(URI.create("http://" + host + "/access"))
			        .header("Content-Type", "application/x-www-form-urlencoded")
			        .POST(BodyPublishers.ofString("code=coccinelle-42")).build();
			var cookie = client.send(login, BodyHandlers.discarding()).headers().firstValue("Set-Cookie")
			        .orElseThrow().split(";")[0];
			var socket = open(client.newWebSocketBuilder().header("Cookie", cookie), game);

			assertThat(socket.isOutputClosed()).isFalse();
			socket.sendClose(WebSocket.NORMAL_CLOSURE, "").get(5, TimeUnit.SECONDS);
		}
	}

	private static WebSocket open(WebSocket.Builder builder, URI address) throws Exception {
		try {
			return builder.buildAsync(address, new WebSocket.Listener() {
			}).get(5, TimeUnit.SECONDS);
		} catch (java.util.concurrent.ExecutionException e) {
			if (e.getCause() instanceof java.net.http.WebSocketHandshakeException refused) {
				throw new IllegalStateException("Refused: " + refused.getResponse().statusCode(), refused);
			}
			throw e;
		}
	}
}
