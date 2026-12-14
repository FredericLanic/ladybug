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
package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Locale;
import java.util.Properties;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

/** Les fichiers de messages : l'anglais par défaut, le français à côté. */
class MessagesFilesTest {

	@Test
	@DisplayName("le français et l'anglais ont les mêmes clés")
	void frenchAndEnglishHaveTheSameKeys() throws IOException {
		assertThat(load("/messages_fr.properties").stringPropertyNames())
		        .isEqualTo(load("/messages.properties").stringPropertyNames());
	}

	@Test
	@DisplayName("un poste ni français ni anglais lit l'anglais")
	void anotherLanguageReadsEnglish() {
		var before = Locale.getDefault();
		try {
			Locale.setDefault(Locale.GERMANY);
			var source = new ResourceBundleMessageSource();
			source.setBasename("messages");
			source.setDefaultEncoding("UTF-8");

			assertThat(source.getMessage("getReady", null, Locale.getDefault())).isEqualTo("gET READY");
			assertThat(source.getMessage("getReady", null, Locale.FRANCE)).isEqualTo("pREPARE TOI");
		} finally {
			Locale.setDefault(before);
		}
	}

	private static Properties load(String file) throws IOException {
		var properties = new Properties();
		try (var stream = MessagesFilesTest.class.getResourceAsStream(file)) {
			properties.load(stream);
		}
		return properties;
	}
}
