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
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;

class AccessConfigurationTest {
	private final AccessConfiguration configuration = new AccessConfiguration();

	@Test
	void withoutACodeTheServerStaysOpen() {
		assertThat(configuration.accessFilter("", false, true).isEnabled()).isFalse();
	}

	@Test
	void aLongEnoughCodeClosesTheServer() {
		assertThat(configuration.accessFilter("coccinelle-42", true, true).isEnabled()).isTrue();
	}

	@Test
	void anOnlineServerDoesNotStartWithoutACode() {
		assertThatIllegalStateException().isThrownBy(() -> configuration.accessFilter(" ", true, true));
	}

	@Test
	void aPrivateNetworkMayUseThePlainCookieButNotAnOnlineServer() {
		assertThat(configuration.accessFilter("coccinelle-42", false, false).isEnabled()).isTrue();
		assertThatIllegalStateException().isThrownBy(() -> configuration.accessFilter("coccinelle-42", true, false));
	}

	@Test
	void aShortCodeIsRefused() {
		assertThatIllegalStateException().isThrownBy(() -> configuration.accessFilter("court", false, true));
	}
}
