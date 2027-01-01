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
package com.kycox.game.constant.ghost;

import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.io.IOException;
import java.util.Locale;

import javax.imageio.ImageIO;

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

	@ParameterizedTest
	@EnumSource(GhostColor.class)
	@DisplayName("La couleur de dessin est une teinte de l'image du fantôme")
	void paintComesFromTheImage(GhostColor color) throws IOException {
		var path = "/images/ghosts/color/" + color.name().toLowerCase(Locale.ROOT) + ".png";
		var image = ImageIO.read(getClass().getResource(path));
		var opaque = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());

		assertThat(opaque).contains(GhostPalette.of(color).getRGB());
	}

	@Test
	@DisplayName("Sans couleur, le debug dessine en blanc")
	void missingColorIsWhiteInDebug() {
		assertThat(GhostPalette.of(null)).isEqualTo(Color.WHITE);
	}
}
