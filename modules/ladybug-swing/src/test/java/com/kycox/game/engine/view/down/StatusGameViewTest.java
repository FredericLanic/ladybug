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
package com.kycox.game.engine.view.down;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Taille du dessin de Ladybug à côté des vies (étape 2.8) : toute la hauteur de
 * la bande, au plus une case (48 px).
 */
class StatusGameViewTest {

	@Test
	void imageUsesTheWholeBandOnTheMac() {
		// zone de 101 px sur le Mac : bande du score de 50 px
		assertThat(StatusGameView.imageSize(50, 2)).isEqualTo(46);
	}

	@Test
	void theBandCanBeDrawnBeforeTheFirstBeat() {
		// étape 4.1 : la fenêtre est dessinée avant que la boucle du jeu ne démarre ;
		// le bandeau n'a alors reçu ni message ni image (NullPointerException vue au lancement)
		var view = new StatusGameView();
		view.setSize(672, 50);
		var image = new BufferedImage(672, 50, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();

		assertThatCode(() -> view.display(graphics)).doesNotThrowAnyException();
		graphics.dispose();
	}

	@Test
	void imageNeverExceedsOneBlock() {
		// zone de 144 px sur le HP : bande de 72 px, mais dessin plafonné à 48
		assertThat(StatusGameView.imageSize(72, 2)).isEqualTo(StatusGameView.MAX_IMAGE_SIZE).isEqualTo(48);
	}

	@Test
	void ghostsAreDrawnOneAfterTheOtherAfterLadybug() {
		// 20.4.3 : Ladybug en premier, puis chaque fantôme humain, au même écart que l'ancien fantôme unique
		assertThat(StatusGameView.slotX(0, 46, 2)).isEqualTo(2);
		assertThat(StatusGameView.slotX(1, 46, 2)).isEqualTo(2 + 46 + StatusGameView.SLOT_GAP);
		assertThat(StatusGameView.slotX(3, 46, 2)).isEqualTo(2 + 3 * (46 + StatusGameView.SLOT_GAP));
	}

	@Test
	void theBandCanDrawThreeHumanGhosts() {
		var view = new StatusGameView();
		view.setSize(672, 50);
		var sprite = new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB);
		view.setPlayers(List.of(new StatusGameView.PlayerLives(sprite, 3), new StatusGameView.PlayerLives(sprite, 3),
		        new StatusGameView.PlayerLives(sprite, 2), new StatusGameView.PlayerLives(sprite, 1)));
		var image = new BufferedImage(672, 50, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();

		assertThatCode(() -> view.display(graphics)).doesNotThrowAnyException();
		graphics.dispose();
	}

	private static final int WIDTH = 672;
	private static final int HEIGHT = 50;

	/** Un bandeau prêt à dessiner : Ladybug transparente, pour ne voir que les textes. */
	private static StatusGameView band(boolean inGame, String message) {
		var view = new StatusGameView();
		view.init();
		view.setSize(WIDTH, HEIGHT);
		view.setPlayers(List.of(new StatusGameView.PlayerLives(
		        new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB), 3)));
		view.setScore(1250);
		view.setInGame(inGame);
		view.setCurrentProgramMessage(message);
		return view;
	}

	private static BufferedImage paint(StatusGameView view) {
		var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
		return image;
	}

	/** Nombre de pixels blancs (les textes du score et du message) dans une colonne de l'image. */
	private static int whitePixels(BufferedImage image, int fromX, int toX) {
		var count = 0;
		for (var x = fromX; x < toX; x++) {
			for (var y = 0; y < image.getHeight(); y++) {
				if (image.getRGB(x, y) == Color.WHITE.getRGB()) {
					count++;
				}
			}
		}
		return count;
	}

	@Test
	@DisplayName("Le fond du bandeau est noir")
	void backgroundIsBlack() {
		assertThat(band(false, null).getBackground()).isEqualTo(Color.BLACK);
	}

	@Test
	@DisplayName("En jeu, le score s'écrit au milieu du bandeau ; hors jeu, rien au milieu")
	void scoreIsWrittenInTheMiddleOnlyInGame() {
		var middle = WIDTH / 3;
		assertThat(whitePixels(paint(band(true, null)), middle, 2 * middle)).isPositive();
		assertThat(whitePixels(paint(band(false, null)), middle, 2 * middle)).isZero();
	}

	@Test
	@DisplayName("Le message du programme s'écrit à droite du bandeau")
	void programMessageIsWrittenOnTheRight() {
		var right = 2 * WIDTH / 3;
		assertThat(whitePixels(paint(band(false, "PRESS SPACE")), right, WIDTH)).isPositive();
		assertThat(whitePixels(paint(band(false, null)), right, WIDTH)).isZero();
	}

	@Test
	@DisplayName("Le nombre de vies de Ladybug s'écrit en jaune à côté de son image")
	void ladybugLivesAreWrittenInYellow() {
		var image = paint(band(false, null));
		var yellow = 0;
		for (var x = 0; x < WIDTH / 3; x++) {
			for (var y = 0; y < HEIGHT; y++) {
				if (image.getRGB(x, y) == Color.YELLOW.getRGB()) {
					yellow++;
				}
			}
		}
		assertThat(yellow).isPositive();
	}

	@ParameterizedTest
	@ValueSource(ints = { 50, 72 })
	@DisplayName("six joueurs sur le Mac ou le HP : le score passe à droite et reste dans le bandeau")
	void theScoreStaysVisibleBesideSixPlayers(int height) {
		var view = band(true, null);
		view.setSize(WIDTH, height);
		var sprite = new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB);
		view.setPlayers(java.util.Collections.nCopies(6, new StatusGameView.PlayerLives(sprite, 3)));
		var image = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();

		var playersEnd = StatusGameView.slotX(6, StatusGameView.imageSize(height, 2), 2);
		assertThat(whitePixels(image, playersEnd, WIDTH)).isPositive();
		assertThat(whitePixels(image, 0, playersEnd)).isZero();
	}
}
