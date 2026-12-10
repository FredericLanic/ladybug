package com.kycox.game.constant.ghost;

import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.engine.view.ghost.GhostPalette;

/**
 * Couleurs des fantômes dans la vue (étape 6.6) : chaque couleur connue a son
 * image, et une couleur absente ne fait pas planter l'affichage.
 */
class GhostsBodyImagesTest {

	@ParameterizedTest
	@EnumSource(GhostColor.class)
	@DisplayName("Chaque couleur connue a l'image de même nom")
	void everyColorHasItsImage(GhostColor color) {
		assertThat(GhostsBodyImages.of(color).name()).isEqualTo(color.name());
	}

	@Test
	@DisplayName("Sans couleur, l'image par défaut est utilisée")
	void missingColorFallsBackToDefaultImage() {
		assertThat(GhostsBodyImages.of(null)).isNotNull();
	}

	@ParameterizedTest
	@EnumSource(GhostColor.class)
	@DisplayName("Chaque couleur de fantôme a sa couleur de dessin, différente du blanc")
	void everyColorHasItsPaint(GhostColor color) {
		assertThat(GhostPalette.of(color)).isNotNull().isNotEqualTo(Color.WHITE);
	}

	@Test
	@DisplayName("Les quatre couleurs de fantôme se dessinent chacune d'une couleur à elle")
	void paintsAreAllDifferent() {
		assertThat(java.util.Arrays.stream(GhostColor.values()).map(GhostPalette::of)).doesNotHaveDuplicates();
	}

	@Test
	@DisplayName("Sans couleur, le debug dessine en blanc")
	void missingColorIsWhiteInDebug() {
		assertThat(GhostPalette.of(null)).isEqualTo(Color.WHITE);
	}
}
