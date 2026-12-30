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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Les réglages du poste : adresse et code d'accès, lus hors du dépôt. */
class OnlineSettingsTest {
	@TempDir
	Path directory;

	private OnlineSettings read(String property, Map<String, String> environment) {
		return OnlineSettings.read(name -> OnlineSettings.URL_PROPERTY.equals(name) ? property : null, environment,
		        directory);
	}

	@Test
	void thePropertyGivesTheAddress() {
		var settings = read("https://ladybug.example.org", Map.of());

		assertThat(settings.server()).isPresent();
		assertThat(settings.server().get().web().getHost()).isEqualTo("ladybug.example.org");
	}

	@Test
	void theVariableGivesTheAddressWhenThereIsNoProperty() {
		var settings = read(null, Map.of(OnlineSettings.URL_VARIABLE, "http://192.168.1.20:8080"));

		assertThat(settings.server()).isPresent();
		assertThat(settings.server().get().web().getScheme()).isEqualTo("http");
	}

	@Test
	void thePropertyWinsOverTheVariable() {
		var settings = read("https://a.example.org", Map.of(OnlineSettings.URL_VARIABLE, "https://b.example.org"));

		assertThat(settings.server().get().web().getHost()).isEqualTo("a.example.org");
	}

	@Test
	void noAddressMeansNoServer() {
		assertThat(read(null, Map.of()).server()).isEmpty();
		assertThat(read("  ", Map.of()).server()).isEmpty();
	}

	@Test
	void anAddressThatIsNotOneMeansNoServer() {
		assertThat(read("ftp://serveur.example.org", Map.of()).server()).isEmpty();
	}

	@Test
	void theAccessCodeComesFromTheVariable() {
		var settings = read(null, Map.of(OnlineSettings.ACCESS_CODE_VARIABLE, " secret-1234 "));

		assertThat(settings.accessCode()).isEqualTo("secret-1234");
	}

	@Test
	void theAccessCodeComesFromTheFileNextToTheGame() throws IOException {
		Files.writeString(directory.resolve(OnlineSettings.ACCESS_CODE_FILE), "dans-le-fichier\n");

		assertThat(read(null, Map.of()).accessCode()).isEqualTo("dans-le-fichier");
	}

	@Test
	void theAccessCodePropertyWinsOverTheVariableAndTheFile() throws IOException {
		Files.writeString(directory.resolve(OnlineSettings.ACCESS_CODE_FILE), "dans-le-fichier");

		var settings = OnlineSettings.read(Map.of(OnlineSettings.ACCESS_CODE_PROPERTY, " de-la-commande ")::get,
		        Map.of(OnlineSettings.ACCESS_CODE_VARIABLE, "de-la-variable"), directory);

		assertThat(settings.accessCode()).isEqualTo("de-la-commande");
	}

	@Test
	void anEmptyAccessCodePropertyIsIgnored() {
		var settings = OnlineSettings.read(Map.of(OnlineSettings.ACCESS_CODE_PROPERTY, "  ")::get,
		        Map.of(OnlineSettings.ACCESS_CODE_VARIABLE, "de-la-variable"), directory);

		assertThat(settings.accessCode()).isEqualTo("de-la-variable");
	}

	@Test
	void theVariableWinsOverTheFile() throws IOException {
		Files.writeString(directory.resolve(OnlineSettings.ACCESS_CODE_FILE), "dans-le-fichier");

		var settings = read(null, Map.of(OnlineSettings.ACCESS_CODE_VARIABLE, "variable"));

		assertThat(settings.accessCode()).isEqualTo("variable");
	}

	@Test
	void anOpenServerNeedsNoAccessCode() {
		assertThat(read(null, Map.of()).accessCode()).isEmpty();
	}
}
