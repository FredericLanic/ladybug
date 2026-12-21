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

import com.kycox.game.menu.OnlineProgress;

import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

/** L'assemblage de la connexion : les réglages du poste et le connecteur, sans rien connecter. */
class OnlineConfigurationTest {
	private final OnlineConfiguration configuration = new OnlineConfiguration();

	@Test
	void theSettingsAreReadFromThePost() {
		assertThat(configuration.onlineSettings()).isNotNull();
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
