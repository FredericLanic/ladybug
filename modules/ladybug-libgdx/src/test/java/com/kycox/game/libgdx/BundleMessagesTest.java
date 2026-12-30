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
package com.kycox.game.libgdx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BundleMessagesTest {

	@Test
	@DisplayName("un poste français lit le français")
	void aFrenchDeviceReadsFrench() {
		assertThat(new BundleMessages(Locale.FRANCE).getMessage("getReady")).isEqualTo("pREPARE TOI");
	}

	@Test
	@DisplayName("les accents sont lus en UTF-8")
	void accentsAreReadAsUtf8() {
		assertThat(new BundleMessages(Locale.FRANCE).getMessage("menu.start.level")).startsWith("Niveau de départ");
	}

	@Test
	@DisplayName("un poste ni français ni anglais lit l'anglais")
	void anotherLanguageReadsEnglish() {
		assertThat(new BundleMessages(Locale.GERMANY).getMessage("getReady")).isEqualTo("gET READY");
	}

	@Test
	@DisplayName("une clé inconnue se lit telle quelle")
	void anUnknownKeyIsReadAsIs() {
		assertThat(new BundleMessages(Locale.FRANCE).getMessage("no.such.key")).isEqualTo("no.such.key");
	}

	@Test
	@DisplayName("sans le fichier anglais, le jeu le dit")
	void theEnglishFileIsRequired() {
		assertThatThrownBy(() -> new BundleMessages(Locale.FRANCE, file -> null))
		        .isInstanceOf(IllegalStateException.class).hasMessageContaining("messages.properties");
	}

	@Test
	@DisplayName("un fichier illisible est signalé avec son nom")
	void anUnreadableFileIsReportedByName() {
		assertThatThrownBy(() -> new BundleMessages(Locale.FRANCE, file -> broken()))
		        .isInstanceOf(UncheckedIOException.class).hasMessageContaining("messages.properties");
	}

	private static InputStream broken() {
		return new InputStream() {
			@Override
			public int read() throws IOException {
				throw new IOException("broken");
			}
		};
	}
}
