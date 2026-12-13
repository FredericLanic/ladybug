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
package com.kycox.game.engine.view.ghost;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.engine.view.images.GhostEyesImages;
import com.kycox.game.engine.view.images.GhostHatImages;
import com.kycox.game.engine.view.images.GhostHeadbandImages;
import com.kycox.game.engine.view.images.GhostsColorImages;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Images des fantômes (I17a) : corps selon l'état, yeux selon la direction, bandeau et chapeau
 * selon les réglages. Les vues qui clignotent ({@link GhostFlashView}) ou tournent les yeux
 * ({@link GhostDyingView}) ont un minuteur Swing : les vérifications qui dépendent de leur état
 * tournent sur le fil Swing, où le minuteur ne peut pas les interrompre.
 */
class GhostViewsTest {

	private static GhostSnapshot ghost(GhostStatus status, Position direction, boolean camouflage) {
		return new GhostSnapshot("Krok", GhostColor.RED, new Position(0, 0), new Position(0, 0), direction, status,
		        true, 3, camouflage, false, false, 0, MoveStyle.MOVE_DEFAULT, 0, null);
	}

	private static GhostView view(boolean headband, boolean hat) {
		var properties = mock(GameProperties.class);
		when(properties.hasGhostHeadBand()).thenReturn(headband);
		when(properties.hasGhostHat()).thenReturn(hat);
		return new GhostView(properties);
	}

	/** Les pixels d'une image, pour comparer deux dessins. */
	private static int[] pixels(Image image) {
		var copy = new BufferedImage(image.getWidth(null), image.getHeight(null), BufferedImage.TYPE_INT_ARGB);
		var graphics = copy.createGraphics();
		graphics.drawImage(image, 0, 0, null);
		graphics.dispose();
		return copy.getRGB(0, 0, copy.getWidth(), copy.getHeight(), null, 0, copy.getWidth());
	}

	private static void onSwingThread(Runnable checks) throws Exception {
		SwingUtilities.invokeAndWait(checks);
	}

	@Test
	@DisplayName("Fantôme normal : son corps de couleur, ou le camouflage")
	void defaultBodyFollowsColorOrCamouflage() {
		var view = GhostDefaultView.getInstance();
		assertThat(view.getImage(ghost(GhostStatus.NORMAL, GameMainConstants.POINT_LEFT, false)))
		        .isSameAs(GhostsBodyImages.RED.getImage());
		assertThat(view.getImage(ghost(GhostStatus.NORMAL, GameMainConstants.POINT_LEFT, true)))
		        .isSameAs(GhostsColorImages.GHOST_CAMOUFLAGE_COLOR.getImage());
	}

	@Test
	@DisplayName("Fantôme effrayé : gris, ou gris camouflé")
	void scaredBodyIsGrey() {
		var view = GhostScaredView.getInstance();
		assertThat(view.getImage(ghost(GhostStatus.SCARED, GameMainConstants.POINT_LEFT, false)))
		        .isSameAs(GhostsColorImages.GHOST_GREY_COLOR.getImage());
		assertThat(view.getImage(ghost(GhostStatus.SCARED, GameMainConstants.POINT_LEFT, true)))
		        .isSameAs(GhostsColorImages.GHOST_GRAY_CAMOUFLAGE_COLOR.getImage());
	}

	@Test
	@DisplayName("Fantôme qui clignote : alterne entre effrayé et normal à chaque battement")
	void flashAlternatesScaredAndDefault() throws Exception {
		var ghost = ghost(GhostStatus.FLASH, GameMainConstants.POINT_LEFT, false);
		var scared = GhostScaredView.getInstance().getImage(ghost);
		var normal = GhostDefaultView.getInstance().getImage(ghost);
		onSwingThread(() -> {
			var flash = GhostFlashView.getInstance();
			var first = flash.getImage(ghost);
			flash.doAction();
			var second = flash.getImage(ghost);
			assertThat(Set.of(first, second)).containsExactlyInAnyOrder(scared, normal);
		});
	}

	@Test
	@DisplayName("Fantôme mangé : les yeux tournent, quatre images puis retour au début")
	void dyingEyesTurnInFourSteps() throws Exception {
		onSwingThread(() -> {
			var dying = GhostDyingView.getInstance();
			var start = dying.getImage();
			Set<Image> seen = new HashSet<>();
			for (var step = 0; step < 4; step++) {
				seen.add(dying.getImage());
				dying.doAction();
			}
			assertThat(dying.getImage()).isSameAs(start);
			assertThat(seen).containsExactlyInAnyOrder(GhostEyesImages.GHOST_LEFT_EYES.getImage(),
			        GhostEyesImages.GHOST_UP_EYES.getImage(), GhostEyesImages.GHOST_RIGHT_EYES.getImage(),
			        GhostEyesImages.GHOST_DOWN_EYES.getImage());
		});
	}

	@Test
	@DisplayName("Les yeux suivent la direction : quatre directions, quatre dessins différents")
	void eyesFollowDirection() {
		var view = view(false, false);
		Set<String> drawings = new HashSet<>();
		for (var direction : new Position[] { GameMainConstants.POINT_LEFT, GameMainConstants.POINT_RIGHT,
		        GameMainConstants.POINT_UP, GameMainConstants.POINT_DOWN }) {
			drawings.add(java.util.Arrays.toString(pixels(view.getImage(ghost(GhostStatus.NORMAL, direction, false)))));
		}
		assertThat(drawings).hasSize(4);
	}

	@Test
	@DisplayName("Le bandeau suit la direction et change le dessin")
	void headbandChangesDrawingForEachDirection() {
		var plain = view(false, false);
		var withHeadband = view(true, false);
		Set<String> drawings = new HashSet<>();
		for (var direction : new Position[] { GameMainConstants.POINT_LEFT, GameMainConstants.POINT_RIGHT,
		        GameMainConstants.POINT_UP, GameMainConstants.POINT_DOWN }) {
			var ghost = ghost(GhostStatus.NORMAL, direction, false);
			var drawing = pixels(withHeadband.getImage(ghost));
			assertThat(drawing).isNotEqualTo(pixels(plain.getImage(ghost)));
			drawings.add(java.util.Arrays.toString(drawing));
		}
		assertThat(drawings).hasSize(4);
	}

	@Test
	@DisplayName("Le chapeau change le dessin, même pour un fantôme mangé")
	void hatIsAddedEvenWhenDying() throws Exception {
		var plain = view(false, false);
		var withHat = view(false, true);
		var normal = ghost(GhostStatus.NORMAL, GameMainConstants.POINT_LEFT, false);
		assertThat(pixels(withHat.getImage(normal))).isNotEqualTo(pixels(plain.getImage(normal)));
		var dying = ghost(GhostStatus.DYING, GameMainConstants.POINT_LEFT, false);
		onSwingThread(() -> assertThat(pixels(withHat.getImage(dying)))
		        .isNotEqualTo(pixels(GhostDyingView.getInstance().getImage())));
		assertThat(GhostHatImages.GHOST_HAT.getImage()).isNotNull();
	}

	@Test
	@DisplayName("Fantôme mangé : seulement les yeux, sans corps ni bandeau")
	void dyingGhostIsOnlyEyes() throws Exception {
		var view = view(true, false);
		var dying = ghost(GhostStatus.DYING, GameMainConstants.POINT_LEFT, false);
		onSwingThread(() -> assertThat(view.getImage(dying)).isSameAs(GhostDyingView.getInstance().getImage()));
	}

	@ParameterizedTest
	@EnumSource(value = GhostStatus.class, names = { "NORMAL", "SCARED", "FLASH", "REGENERATED", "AUTOGENERATED" })
	@DisplayName("Fantôme vivant : le dessin a la taille du corps")
	void livingGhostKeepsBodySize(GhostStatus status) {
		var body = GhostsBodyImages.RED.getImage();
		var image = view(true, true).getImage(ghost(status, GameMainConstants.POINT_UP, false));
		assertThat(image.getWidth(null)).isEqualTo(body.getWidth(null));
		assertThat(image.getHeight(null)).isEqualTo(body.getHeight(null));
	}

	@Test
	@DisplayName("Chaque image de bandeau est chargée")
	void headbandImagesAreLoaded() {
		for (var headband : GhostHeadbandImages.values()) {
			assertThat(headband.getImage().getWidth(null)).isPositive();
		}
	}
}
