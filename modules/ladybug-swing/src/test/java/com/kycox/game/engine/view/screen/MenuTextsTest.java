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

import java.awt.font.FontRenderContext;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/** Les textes du menu s'écrivent avec la police du jeu, qui n'a pas tous les caractères. */
class MenuTextsTest {
	private static final int NARROWEST_MAZE_IN_BLOCKS = 15;

	@ParameterizedTest
	@ValueSource(strings = { "/messages.properties", "/messages_fr.properties" })
	void everyMenuTextFitsTheNarrowestMazeInTheGameFont(String file) throws IOException {
		var font = GameFont.PACFONT.getDefaultFont();
		var context = new FontRenderContext(null, true, false);
		var texts = new Properties();
		try (var reader = new InputStreamReader(getClass().getResourceAsStream(file), StandardCharsets.UTF_8)) {
			texts.load(reader);
		}

		texts.stringPropertyNames().stream().filter(key -> key.startsWith("menu.") || key.startsWith("credits.")
		        || key.startsWith("room."))
		        .map(texts::getProperty)
		        // les symboles de manette ({MENU}…) sont dessinés, pas écrits avec la police
		        .map(text -> text.replaceAll("\\{[A-Z_]+}", "")).forEach(text -> {
			        assertThat(font.canDisplayUpTo(text)).as(text).isEqualTo(-1);
			        assertThat(text).as(text).doesNotContainPattern("[0-9()]");
			        assertThat(font.getStringBounds(text, context).getWidth()).as(text)
			                .isLessThan(NARROWEST_MAZE_IN_BLOCKS * GameMainConstants.BLOCK_SIZE);
		        });
	}
}
