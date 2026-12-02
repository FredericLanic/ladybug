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
	@DisplayName("le bean du XML du jeu reproduit le thème d'origine")
	void xmlBeanMatchesTheDefaults() {
		// seules les définitions sont lues : le thème est créé à la demande, le reste du jeu n'est pas démarré
		var beans = new DefaultListableBeanFactory();
		new XmlBeanDefinitionReader(beans).loadBeanDefinitions(new ClassPathResource("application-context.xml"));

		assertThat(beans.getBean("MazeTheme", MazeTheme.class)).isEqualTo(MazeTheme.defaults());
	}
}
