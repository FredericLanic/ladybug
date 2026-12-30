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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

class AccessGateTest {

	private final AtomicReference<String> posted = new AtomicReference<>();
	private int status = 303;
	private String cookie = "ladybug-access=123.abc; Path=/; Secure; HttpOnly";
	private HttpServer server;
	private HttpClient client;
	private final CountDownLatch received = new CountDownLatch(1);

	@BeforeEach
	void listen() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/access", exchange -> {
			posted.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			if (cookie != null) {
				exchange.getResponseHeaders().add("Set-Cookie", cookie);
			}
			received.countDown();
			exchange.sendResponseHeaders(status, -1);
			exchange.close();
		});
		server.start();
		client = HttpClient.newHttpClient();
	}

	@AfterEach
	void stop() {
		client.close();
		server.stop(0);
	}

	private AccessResult open(String code) {
		var address = ServerAddress.of("http://localhost:" + server.getAddress().getPort());
		return new AccessGate(client, Duration.ofSeconds(5)).open(address, code);
	}

	@Test
	void wakingTheServerOnlyAsksForTheAccessPage() throws InterruptedException {
		var address = ServerAddress.of("http://localhost:" + server.getAddress().getPort());

		new AccessGate(client, Duration.ofSeconds(5)).wake(address);

		assertThat(received.await(5, TimeUnit.SECONDS)).isTrue();
		assertThat(posted.get()).isEmpty();
	}

	@Test
	void theRightCodeGivesTheCookie() {
		assertThat(open("un code & dix")).isEqualTo(new AccessResult.Granted(Optional.of("ladybug-access=123.abc")));
		assertThat(posted.get()).isEqualTo("code=un+code+%26+dix");
	}

	@Test
	void withoutCodeAProtectedServerSaysOneIsRequired() {
		status = 200;

		assertThat(open("  ")).isEqualTo(new AccessResult.Refused(AccessResult.Reason.CODE_REQUIRED));
		assertThat(posted.get()).isEmpty();
	}

	@Test
	void withoutCodeAnOpenServerLetsIn() {
		status = 404;

		assertThat(open("")).isEqualTo(new AccessResult.Granted(Optional.empty()));
	}

	@Test
	void withoutCodeAnUnexpectedAnswerIsReported() {
		status = 500;

		assertThat(open("")).isEqualTo(new AccessResult.Refused(AccessResult.Reason.UNEXPECTED_ANSWER));
	}

	@Test
	void withoutCodeASilentServerIsUnreachable() {
		server.stop(0);

		assertThat(open("")).isEqualTo(new AccessResult.Refused(AccessResult.Reason.UNREACHABLE));
	}

	@Test
	void anOpenServerAsksForNothing() {
		status = 404;

		assertThat(open("coccinelle-42")).isEqualTo(new AccessResult.Granted(Optional.empty()));
	}

	@ParameterizedTest
	@CsvSource({ "401, WRONG_CODE", "429, TOO_MANY_ATTEMPTS", "500, UNEXPECTED_ANSWER" })
	void aRefusalSaysWhy(int answer, AccessResult.Reason reason) {
		status = answer;

		assertThat(open("coccinelle-42")).isEqualTo(new AccessResult.Refused(reason));
	}

	@Test
	void anAcceptanceWithoutCookieIsNotOne() {
		cookie = null;

		assertThat(open("coccinelle-42"))
		        .isEqualTo(new AccessResult.Refused(AccessResult.Reason.UNEXPECTED_ANSWER));
	}

	@Test
	void aSilentServerIsUnreachable() {
		server.stop(0);

		assertThat(open("coccinelle-42")).isEqualTo(new AccessResult.Refused(AccessResult.Reason.UNREACHABLE));
	}

	@Test
	void anInterruptionIsKeptOnTheThread() throws Exception {
		var interrupted = mock(HttpClient.class);
		when(interrupted.<Void>send(any(), any(HttpResponse.BodyHandler.class))).thenThrow(new InterruptedException());

		var result = new AccessGate(interrupted, Duration.ofSeconds(5))
		        .open(ServerAddress.of("jeu.exemple.fr"), "coccinelle-42");

		assertThat(result).isEqualTo(new AccessResult.Refused(AccessResult.Reason.UNREACHABLE));
		assertThat(Thread.interrupted()).isTrue();
	}
}
