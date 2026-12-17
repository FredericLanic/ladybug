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
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.WebSocket;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * Le serveur derrière un proxy HTTPS comme celui de Render (étape W8d) : le
 * navigateur parle à l'adresse publique, le serveur ne voit que du HTTP.
 */
@Timeout(60)
@Tag("integration")
class ReverseProxyTest {

	@TempDir
	private Path saveDirectory;

	@Test
	void theWebSocketOfThePublicAddressIsAcceptedOnlyWhenTheProxyHeadersAreRead() throws Exception {
		assertThat(opens(false)).isFalse();
		assertThat(opens(true)).isTrue();
	}

	@Test
	void everyPageCarriesTheSecurityHeaders() throws Exception {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0"); var client = HttpClient.newHttpClient()) {
			var port = context.getEnvironment().getProperty("local.server.port");

			var response = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/unknown")).build(),
			        BodyHandlers.discarding());

			assertThat(response.headers().firstValue("Content-Security-Policy")).isPresent();
			assertThat(response.headers().firstValue("X-Frame-Options")).hasValue("DENY");
		}
	}

	private boolean opens(boolean readProxyHeaders) throws Exception {
		var options = new java.util.ArrayList<>(java.util.List.of("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0"));
		if (readProxyHeaders) {
			options.add("--server.forward-headers-strategy=framework");
		}
		try (var context = ServerApplication.builder().run(options.toArray(String[]::new));
		        var client = HttpClient.newHttpClient()) {
			var address = URI.create("ws://localhost:" + context.getEnvironment().getProperty("local.server.port")
			        + WebSocketConfiguration.PATH);
			try {
				var socket = client.newWebSocketBuilder().header("Origin", "https://ladybug.example.test")
				        .header("X-Forwarded-Proto", "https").header("X-Forwarded-Host", "ladybug.example.test")
				        .header("X-Forwarded-Port", "443").buildAsync(address, new WebSocket.Listener() {
				        }).get(5, TimeUnit.SECONDS);
				socket.sendClose(WebSocket.NORMAL_CLOSURE, "").get(5, TimeUnit.SECONDS);
				return true;
			} catch (java.util.concurrent.ExecutionException refused) {
				return false;
			}
		}
	}
}
