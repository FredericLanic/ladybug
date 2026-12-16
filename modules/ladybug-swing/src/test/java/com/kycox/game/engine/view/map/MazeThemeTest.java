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
package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.io.ClassPathResource;

import com.kycox.game.engine.view.ViewConfiguration;

/**
 * Tests de {@link MazeTheme}, le thème du labyrinthe (étape 7E).
 */
class MazeThemeTest {

	@Test
	@DisplayName("le thème par défaut est celui d'origine de Ladybug")
	void defaultsAreTheOriginalColours() {
		var theme = MazeTheme.defaults();

		assertThat(theme.wall()).isEqualTo(new Color(33, 33, 255));
		assertThat(theme.newLifeGold()).isEqualTo(new Color(255, 196, 36));
		assertThat(theme.ghostReviver()).isEqualTo(new Color(128, 255, 255));
		assertThat(theme.teleportation()).isEqualTo(new Color(255, 255, 255));
		assertThat(theme.strokeWidth()).isEqualTo(2);
	}

	@Test
	@DisplayName("les couleurs s'écrivent en #RRGGBB")
	void coloursAreReadFromHexadecimal() {
		var theme = MazeTheme.fromHex("#112233", "#445566", "#778899", "#AABBCC", 5, 0.25);

		assertThat(theme.wall()).isEqualTo(new Color(0x11, 0x22, 0x33));
		assertThat(theme.newLifeGold()).isEqualTo(new Color(0x44, 0x55, 0x66));
		assertThat(theme.ghostReviver()).isEqualTo(new Color(0x77, 0x88, 0x99));
		assertThat(theme.teleportation()).isEqualTo(new Color(0xAA, 0xBB, 0xCC));
		assertThat(theme.strokeWidth()).isEqualTo(5);
	}

	@Test
	@DisplayName("une couleur illisible est refusée avec un message qui dit laquelle")
	void unreadableColourIsRefused() {
		assertThatThrownBy(() -> MazeTheme.fromHex("#2121FF", "or", "#80FFFF", "#FFFFFF", 2, 0.4))
		        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("newLifeGold")
		        .hasMessageContaining("or");
	}

	@Test
	@DisplayName("une épaisseur nulle ou négative est refusée")
	void nonPositiveStrokeIsRefused() {
		assertThatThrownBy(() -> MazeTheme.fromHex("#2121FF", "#FFC424", "#80FFFF", "#FFFFFF", 0, 0.4))
		        .isInstanceOf(IllegalArgumentException.class);
	}

	@Tag("integration")
	@Test
	@DisplayName("ladybug.properties reproduit le thème d'origine, avec les murs en tube")
	void propertiesFileMatchesTheDefaults() throws IOException {
		// le vrai fichier ladybug.properties, lu par ViewConfiguration comme au lancement du jeu
		var properties = new Properties();
		try (var in = new ClassPathResource("ladybug.properties").getInputStream()) {
			properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
		}
		try (var context = new AnnotationConfigApplicationContext()) {
			context.getEnvironment().getPropertySources().addFirst(new PropertiesPropertySource("file", properties));
			context.register(ViewConfiguration.class);
			context.refresh();

			assertThat(context.getBean(MazeTheme.class)).isEqualTo(MazeTheme.defaults().withTubeWalls(true));
		}
	}

	@Test
	@DisplayName("le thème par défaut garde le trait plat d'origine")
	void defaultsAreFlat() {
		assertThat(MazeTheme.defaults().tubeWalls()).isFalse();
		assertThat(MazeTheme.fromHex("#2121FF", "#FFC424", "#80FFFF", "#FFFFFF", 2, 0.4).tubeWalls()).isFalse();
		assertThat(MazeTheme.fromHex("#2121FF", "#FFC424", "#80FFFF", "#FFFFFF", 2, 0.4, true).tubeWalls()).isTrue();
	}

	@Test
	@DisplayName("le tube a quatre couches : bord sombre, cœur, bande claire, liseré décalé")
	void tubeHasFourLayers() {
		var layers = MazeTheme.defaults().tubeLayers();

		assertThat(layers).extracting(MazeTheme.TubeLayer::width).containsExactly(8, 6, 3, 1);
		assertThat(layers).extracting(MazeTheme.TubeLayer::offset).containsExactly(0, 0, 0, 1);
		assertThat(layers.get(1).color()).isEqualTo(MazeTheme.defaults().wall());
		assertThat(brightness(layers.get(0).color())).isLessThan(brightness(layers.get(1).color()));
		assertThat(brightness(layers.get(2).color())).isGreaterThan(brightness(layers.get(1).color()));
		assertThat(brightness(layers.get(3).color())).isGreaterThan(brightness(layers.get(2).color()));
	}

	@Test
	@DisplayName("le tube suit l'épaisseur du trait")
	void tubeFollowsTheStrokeWidth() {
		var theme = new MazeTheme(Color.BLUE, Color.YELLOW, Color.CYAN, Color.WHITE, 1, 0.4, true);

		assertThat(theme.tubeLayers()).extracting(MazeTheme.TubeLayer::width).containsExactly(4, 3, 2, 1);
	}

	private static int brightness(Color color) {
		return color.getRed() + color.getGreen() + color.getBlue();
	}
}
