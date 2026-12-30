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

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.function.Function;

import com.kycox.game.engine.message.LadybugMessagesBundle;

/**
 * Les textes du jeu sans Spring : l'anglais, recouvert par la langue du poste
 * quand elle a son fichier.
 *
 * <p>Les fichiers sont lus en UTF-8 de façon explicite : par défaut, Android les
 * lirait dans un autre codage.</p>
 */
public final class BundleMessages implements LadybugMessagesBundle {
	private static final String ENGLISH_FILE = "/messages.properties";
	private static final String TRANSLATED_FILE = "/messages_%s.properties";

	private final Properties texts = new Properties();

	public BundleMessages(Locale locale) {
		this(locale, BundleMessages.class::getResourceAsStream);
	}

	/**
	 * @param locale la langue du poste
	 * @param files  ouvre un fichier de textes, ou rend {@code null} s'il n'existe pas
	 */
	BundleMessages(Locale locale, Function<String, InputStream> files) {
		if (!read(ENGLISH_FILE, files)) {
			throw new IllegalStateException("Missing texts file " + ENGLISH_FILE);
		}
		read(TRANSLATED_FILE.formatted(locale.getLanguage()), files);
	}

	@Override
	public String getMessage(String key) {
		return texts.getProperty(key, key);
	}

	private boolean read(String file, Function<String, InputStream> files) {
		try (var stream = files.apply(file)) {
			if (stream == null) {
				return false;
			}
			texts.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
			return true;
		} catch (IOException e) {
			throw new UncheckedIOException("Unreadable texts file " + file, e);
		}
	}
}
