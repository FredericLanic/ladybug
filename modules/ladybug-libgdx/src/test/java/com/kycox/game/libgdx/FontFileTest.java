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

import java.util.Collections;
import java.util.Locale;
import java.util.ResourceBundle;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData;

/** Le fichier de la police, lu sans carte graphique. */
class FontFileTest {
	private final BitmapFontData font = new BitmapFontData(
	        new FileHandle("src/main/resources/fonts/ladybug-bold.fnt"), true);

	@ParameterizedTest
	@ValueSource(strings = { "en", "fr" })
	@DisplayName("chaque caractère des messages affichés a son dessin")
	void everyCharacterOfTheMessagesIsDrawn(String language) {
		var messages = ResourceBundle.getBundle("messages", Locale.of(language));

		var characters = Collections.list(messages.getKeys()).stream()
		        .filter(key -> key.startsWith("hud."))
		        .flatMapToInt(key -> messages.getString(key).chars());

		assertThat(characters.filter(character -> !font.hasGlyph((char) character))).isEmpty();
	}
}
