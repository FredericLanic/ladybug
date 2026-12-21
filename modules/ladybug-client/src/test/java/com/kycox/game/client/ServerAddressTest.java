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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ServerAddressTest {

	@ParameterizedTest
	@CsvSource({ "jeu.exemple.fr, https://jeu.exemple.fr/access, wss://jeu.exemple.fr/game",
	        "' https://jeu.exemple.fr/ ', https://jeu.exemple.fr/access, wss://jeu.exemple.fr/game",
	        "http://192.168.1.10:8080, http://192.168.1.10:8080/access, ws://192.168.1.10:8080/game" })
	void thePageAndTheSocketComeFromTheAddress(String text, String page, String socket) {
		var server = ServerAddress.of(text);

		assertThat(server.accessPage()).hasToString(page);
		assertThat(server.gameSocket()).hasToString(socket);
	}

	@ParameterizedTest
	@CsvSource({ "jeu.exemple.fr, https://jeu.exemple.fr/?session=AB23",
	        "' https://jeu.exemple.fr/ ', https://jeu.exemple.fr/?session=AB23",
	        "http://192.168.1.10:8080, http://192.168.1.10:8080/?session=AB23" })
	void theInvitationIsThePageOfTheServerWithTheSessionCode(String text, String link) {
		assertThat(ServerAddress.of(text).invitationFor("AB23")).isEqualTo(link);
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "ftp://jeu.exemple.fr", "https://", "deux mots" })
	void anImpossibleAddressIsRefused(String text) {
		assertThatThrownBy(() -> ServerAddress.of(text)).isInstanceOf(IllegalArgumentException.class);
	}
}
