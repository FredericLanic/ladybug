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
package com.kycox.game.online;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.kycox.game.client.ServerAddress;
import com.kycox.game.menu.OnlineProgress;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

/** L'assemblage de la connexion : les réglages du poste et le connecteur, sans rien connecter. */
class OnlineConfigurationTest {
	private final OnlineConfiguration configuration = new OnlineConfiguration();

	@Test
	void theSettingsAreReadFromThePost() {
		assertThat(configuration.onlineSettings()).isNotNull();
	}

	@Test
	void theLaunchWakesTheServerWithoutTheAccessCode() throws Exception {
		var requests = new LinkedBlockingQueue<String>();
		var server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/access", exchange -> {
			requests.add(exchange.getRequestMethod());
			exchange.sendResponseHeaders(200, -1);
			exchange.close();
		});
		server.start();
		try {
			var address = ServerAddress.of("http://localhost:" + server.getAddress().getPort());

			configuration.serverWakeUp(new OnlineSettings(Optional.of(address), "secret"))
			        .afterSingletonsInstantiated();

			assertThat(requests.poll(5, TimeUnit.SECONDS)).isEqualTo("GET");
		} finally {
			server.stop(0);
		}
	}

	@Test
	void withoutAnAddressThereIsNothingToWake() {
		var wakeUp = configuration.serverWakeUp(new OnlineSettings(Optional.empty(), ""));

		assertThatCode(wakeUp::afterSingletonsInstantiated).doesNotThrowAnyException();
	}

	@Test
	void theConnectorStartsWithoutAnySession() {
		var connector = configuration.onlineConnector(configuration.onlineSettings(), Runnable::run);

		assertThat(connector.session()).isEmpty();
	}

	@Test
	void withoutAnAddressTheConnectorReportsItInsteadOfConnecting() throws InterruptedException {
		var settings = new OnlineSettings(Optional.empty(), "");
		var connector = configuration.onlineConnector(settings, Runnable::run);
		var shown = new LinkedBlockingQueue<OnlineProgress>();

		connector.connect(session -> { }, shown::add);

		assertThat(shown.poll(5, TimeUnit.SECONDS)).isEqualTo(OnlineProgress.NOT_CONFIGURED);
	}
}
