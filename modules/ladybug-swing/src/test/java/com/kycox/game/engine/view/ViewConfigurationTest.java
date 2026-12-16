/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.engine.view;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import com.kycox.game.engine.view.map.MazeTheme;

/** Le thème du labyrinthe : les valeurs d'origine par défaut, réglables par {@code maze.theme.*}. */
class ViewConfigurationTest {

	private static MazeTheme themeWith(java.util.Map<String, Object> properties) {
		try (var context = new AnnotationConfigApplicationContext()) {
			context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", properties));
			context.register(ViewConfiguration.class);
			context.refresh();
			return context.getBean(MazeTheme.class);
		}
	}

	@Test
	@DisplayName("sans clé, le thème garde les valeurs d'origine")
	void defaultsAreTheOriginalTheme() {
		var theme = themeWith(java.util.Map.of());

		assertThat(theme.wall()).isEqualTo(new Color(0x21, 0x21, 0xFF));
		assertThat(theme.newLifeGold()).isEqualTo(new Color(0xFF, 0xC4, 0x24));
		assertThat(theme.ghostReviver()).isEqualTo(new Color(0x80, 0xFF, 0xFF));
		assertThat(theme.teleportation()).isEqualTo(Color.WHITE);
		assertThat(theme.strokeWidth()).isEqualTo(2);
		assertThat(theme.lampSoftness()).isEqualTo(0.4);
		assertThat(theme.tubeWalls()).isTrue();
	}

	@Test
	@DisplayName("les clés maze.theme.* règlent le thème")
	void propertiesTuneTheTheme() {
		var theme = themeWith(java.util.Map.of("maze.theme.wall", "#FF0000", "maze.theme.stroke-width", "3",
		        "maze.theme.lamp-softness", "0.5", "maze.theme.tube-walls", "false"));

		assertThat(theme.wall()).isEqualTo(Color.RED);
		assertThat(theme.strokeWidth()).isEqualTo(3);
		assertThat(theme.lampSoftness()).isEqualTo(0.5);
		assertThat(theme.tubeWalls()).isFalse();
	}

	@Tag("integration")
	@Test
	@DisplayName("un ancien XML qui définit encore MazeTheme ne casse pas le démarrage : le thème des propriétés l'emporte")
	void anOldXmlWithItsOwnThemeDoesNotBreakTheStartup() {
		try (var context = new AnnotationConfigApplicationContext()) {
			context.register(ViewConfiguration.class);
			context.registerBean("MazeTheme", MazeTheme.class, MazeTheme::defaults);
			context.refresh();

			assertThat(context.getBean(MazeTheme.class).tubeWalls()).isTrue(); // le thème des propriétés, pas celui de l'ancien XML (trait plat)
		}
	}

	@Tag("integration")
	@Test
	@DisplayName("une couleur illisible arrête le démarrage avec un message clair")
	void anUnreadableColourStopsTheStartup() {
		assertThatThrownBy(() -> themeWith(java.util.Map.of("maze.theme.wall", "bleu")))
		        .hasRootCauseInstanceOf(IllegalArgumentException.class).hasStackTraceContaining("wall");
	}
}
