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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VictoryScreenTest {
	/** Tient lieu de la police du jeu, qui dessine des figures à la place des chiffres. */
	private static final Font GAME_FONT = new Font(Font.SERIF, Font.PLAIN, 38);

	@Test
	@DisplayName("le titre est écrit avec la police du jeu, le score avec une police qui montre ses chiffres")
	void writesTheScoreWithAReadableFont() {
		var messages = mock(ScreenMessages.class);
		when(messages.get("victory")).thenReturn("victoire");
		when(messages.withNumber("finalScore", 12450)).thenReturn("Score 12450");
		var frame = mock(ScreenFrame.class, RETURNS_DEEP_STUBS);
		when(frame.snapshot().score()).thenReturn(12450);

		var fontsByText = drawnFonts(
		        graphics -> new VictoryScreen(new CenteredText(GAME_FONT, font -> mock(FontMetrics.class)), messages)
		                .draw(graphics, frame));

		assertThat(fontsByText).containsEntry("victoire", GAME_FONT).containsKey("Score 12450");
		assertThat(fontsByText.get("Score 12450").getFamily()).isEqualTo(Font.SANS_SERIF);
	}

	@ParameterizedTest
	@ValueSource(strings = { "/messages.properties", "/messages_fr.properties" })
	@DisplayName("le mot « Score » est écrit en casse normale, comme il s'affiche dans une police ordinaire")
	void writesScoreInPlainCase(String file) throws IOException {
		var texts = new Properties();
		try (var stream = getClass().getResourceAsStream(file)) {
			texts.load(stream);
		}

		assertThat(texts.getProperty("finalScore")).isEqualTo("Score");
	}

	/** Chaque texte dessiné, avec la police active à ce moment-là. */
	private static Map<String, Font> drawnFonts(Consumer<Graphics2D> drawing) {
		var graphics = mock(Graphics2D.class);
		var currentFont = new AtomicReference<Font>();
		var fontsByText = new LinkedHashMap<String, Font>();
		doAnswer(call -> {
			currentFont.set(call.getArgument(0));
			return null;
		}).when(graphics).setFont(any());
		doAnswer(call -> {
			fontsByText.put(call.getArgument(0), currentFont.get());
			return null;
		}).when(graphics).drawString(anyString(), anyInt(), anyInt());
		drawing.accept(graphics);
		return fontsByText;
	}
}
