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
package com.kycox.game.engine.view.screen;

import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.engine.view.images.GameFont;
import com.kycox.game.tools.GameMainConstants;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Les textes des salles s'écrivent avec la police du jeu, qui n'a pas tous les caractères ; ceux du menu, avec la
 * police simple de la page web, dans la largeur d'un bouton.
 */
class MenuTextsTest {
	private static final int NARROWEST_MAZE_IN_BLOCKS = 15;
	private static final int PADDING_IN_BUTTON = 20;

	private static Properties load(String file) throws IOException {
		var texts = new Properties();
		try (var reader = new InputStreamReader(MenuTextsTest.class.getResourceAsStream(file), StandardCharsets.UTF_8)) {
			texts.load(reader);
		}
		return texts;
	}

	/** Les textes des clés qui commencent par l'un de ces préfixes, sans les symboles de manette, qui sont dessinés. */
	private static Stream<String> textsOf(Properties texts, String... prefixes) {
		return texts.stringPropertyNames().stream()
		        .filter(key -> Arrays.stream(prefixes).anyMatch(key::startsWith)).map(texts::getProperty)
		        .map(text -> text.replaceAll("\\{[A-Z_]+}", ""));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/messages.properties", "/messages_fr.properties" })
	void everyRoomTextFitsTheNarrowestMazeInTheGameFont(String file) throws IOException {
		var font = GameFont.PACFONT.getDefaultFont();
		var context = new FontRenderContext(null, true, false);

		textsOf(load(file), "room.").forEach(text -> {
			assertThat(font.canDisplayUpTo(text)).as(text).isEqualTo(-1);
			assertThat(text).as(text).doesNotContainPattern("[0-9()]");
			assertThat(font.getStringBounds(text, context).getWidth()).as(text)
			        .isLessThan(NARROWEST_MAZE_IN_BLOCKS * GameMainConstants.BLOCK_SIZE);
		});
	}

	@ParameterizedTest
	@ValueSource(strings = { "/messages.properties", "/messages_fr.properties" })
	void everyMenuTextFitsInAButtonInTheWebFont(String file) throws IOException {
		var font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
		var context = new FontRenderContext(null, true, false);

		textsOf(load(file), "menu.", "credits.", "f1").forEach(text -> assertThat(font.getStringBounds(text, context).getWidth())
		        .as(text).isLessThan(MenuLayout.BOX_WIDTH - PADDING_IN_BUTTON));
	}
}
