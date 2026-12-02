package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.xml.XmlBeanDefinitionReader;
import org.springframework.core.io.ClassPathResource;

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

	@Test
	@DisplayName("le bean du XML du jeu reproduit le thème d'origine, avec les murs en tube")
	void xmlBeanMatchesTheDefaults() {
		// seules les définitions sont lues : le thème est créé à la demande, le reste du jeu n'est pas démarré
		var beans = new DefaultListableBeanFactory();
		new XmlBeanDefinitionReader(beans).loadBeanDefinitions(new ClassPathResource("application-context.xml"));

		assertThat(beans.getBean("MazeTheme", MazeTheme.class)).isEqualTo(MazeTheme.defaults().withTubeWalls(true));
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
