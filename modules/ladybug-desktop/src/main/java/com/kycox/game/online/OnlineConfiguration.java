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

import com.kycox.game.client.AccessGate;
import com.kycox.game.client.WebSocketTransport;
import com.kycox.game.launcher.GuiComponent;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Assemblage Spring de la connexion au serveur en ligne, avec la fenêtre seulement. */
@Configuration
@Profile(GuiComponent.PROFILE)
public class OnlineConfiguration {
	/** Un serveur endormi met plus d'une minute à se réveiller : on lui laisse le temps. */
	private static final Duration PATIENCE = Duration.ofSeconds(90);
	/** Au-delà, un serveur qui n'a pas répondu est sans doute endormi. */
	private static final long SLOW_ANSWER_SECONDS = 3;

	@Bean
	public OnlineSettings onlineSettings() {
		return OnlineSettings.read(System::getProperty, System.getenv(), Path.of("").toAbsolutePath());
	}

	@Bean
	public OnlineConnector onlineConnector(OnlineSettings settings, DisplayThread display) {
		var http = HttpClient.newHttpClient();
		var worker = Executors.newSingleThreadExecutor(task -> {
			var thread = new Thread(task, "online-connection");
			thread.setDaemon(true);
			return thread;
		});
		return new OnlineConnector(settings, new AccessGate(http, PATIENCE),
		        (server, cookie, listener) -> WebSocketTransport.connect(http, server, cookie, PATIENCE, listener),
		        display, worker, CompletableFuture.delayedExecutor(SLOW_ANSWER_SECONDS, TimeUnit.SECONDS), PATIENCE);
	}

	/** Dès le lancement, une demande sans code réveille le serveur : il sera prêt au moment de jouer. */
	@Bean
	public SmartInitializingSingleton serverWakeUp(OnlineSettings settings) {
		return () -> settings.server()
		        .ifPresent(new AccessGate(HttpClient.newHttpClient(), PATIENCE)::wake);
	}
}
