package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * 7E-3 : le voile de la lampe est un cercle lisse, avec un dégradé réglable.
 * Le voile est dessiné sur un fond blanc : un pixel blanc est éclairé, un pixel
 * noir est dans le noir, un gris est dans le dégradé.
 */
class LampVeilTest {
	private static final int SIZE = 800;
	private static final int HALF = GameMainConstants.BLOCK_SIZE / 2;
	private static final double RADIUS = 168;

	private static BufferedImage draw(double softness, List<Position> observers) {
		var theme = new MazeTheme(Color.BLUE, Color.YELLOW, Color.CYAN, Color.WHITE, 2, softness);
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
		var g = image.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, SIZE, SIZE);
		new LampVeil(theme).draw(g, SIZE, SIZE, observers, RADIUS);
		g.dispose();
		return image;
	}

	/** Luminosité (0 à 255) du pixel situé à {@code distance} pixels à droite du centre de l'observateur. */
	private static int brightness(BufferedImage image, Position observer, int distance) {
		return image.getRGB(observer.x() + HALF + distance, observer.y() + HALF) & 0xFF;
	}

	@Test
	@DisplayName("le centre est éclairé, loin du personnage c'est noir")
	void centerLitFarDark() {
		var ladybug = new Position(300, 300);
		var image = draw(0.4, List.of(ladybug));
		assertThat(brightness(image, ladybug, 0)).isEqualTo(255);
		assertThat(brightness(image, ladybug, 250)).isZero();
		assertThat(image.getRGB(10, 10) & 0xFF).isZero();
	}

	@Test
	@DisplayName("le dégradé s'assombrit régulièrement du cœur lumineux jusqu'au bord")
	void gradientDarkensTowardsEdge() {
		var ladybug = new Position(300, 300);
		var image = draw(0.4, List.of(ladybug));
		var coreEnd = (int) (RADIUS * 0.6);
		assertThat(brightness(image, ladybug, coreEnd - 5)).isEqualTo(255);
		var previous = 256;
		for (var distance = coreEnd; distance < RADIUS; distance += 10) {
			var current = brightness(image, ladybug, distance);
			assertThat(current).isLessThanOrEqualTo(previous);
			previous = current;
		}
		assertThat(brightness(image, ladybug, (int) (RADIUS * 0.8))).isBetween(1, 254);
		assertThat(brightness(image, ladybug, (int) RADIUS + 3)).isZero();
	}

	@Test
	@DisplayName("sans adoucissement, le bord est net")
	void hardEdge() {
		var ladybug = new Position(300, 300);
		var image = draw(0, List.of(ladybug));
		assertThat(brightness(image, ladybug, (int) RADIUS - 6)).isGreaterThan(240);
		assertThat(brightness(image, ladybug, (int) RADIUS + 4)).isZero();
	}

	@Test
	@DisplayName("les trous de plusieurs observateurs se combinent")
	void holesAreCombined() {
		var ladybug = new Position(100, 300);
		var ghost = new Position(600, 300);
		var image = draw(0.4, List.of(ladybug, ghost));
		assertThat(brightness(image, ladybug, 0)).isEqualTo(255);
		assertThat(brightness(image, ghost, 0)).isEqualTo(255);
		assertThat(image.getRGB(350, 320) & 0xFF).isZero();
	}

	@Test
	@DisplayName("un adoucissement hors de 0 à 1 est refusé")
	void softnessMustBeBetweenZeroAndOne() {
		org.assertj.core.api.Assertions.assertThatThrownBy(
		        () -> new MazeTheme(Color.BLUE, Color.YELLOW, Color.CYAN, Color.WHITE, 2, 1.5))
		        .isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("lightAt : pleine lumière au cœur, noir au bord et au-delà, fondu entre les deux")
	void lightAtFollowsTheSameGradientAsTheVeil() {
		var theme = new MazeTheme(Color.BLUE, Color.YELLOW, Color.CYAN, Color.WHITE, 2, 0.4);
		var veil = new LampVeil(theme);
		var ladybug = new Position(300, 300);
		var observers = List.of(ladybug);

		assertThat(veil.lightAt(observers, RADIUS, ladybug)).isEqualTo(1.0);
		assertThat(veil.lightAt(observers, RADIUS, new Position(300 + (int) (RADIUS * 0.5), 300))).isEqualTo(1.0);
		assertThat(veil.lightAt(observers, RADIUS, new Position(300 + (int) RADIUS, 300))).isZero();
		assertThat(veil.lightAt(observers, RADIUS, new Position(300 + 400, 300))).isZero();
		var half = veil.lightAt(observers, RADIUS, new Position(300 + (int) (RADIUS * 0.8), 300));
		assertThat(half).isBetween(0.1, 0.9);
		assertThat(veil.lightAt(observers, RADIUS, new Position(300 + (int) (RADIUS * 0.9), 300))).isLessThan(half);
	}

	@Test
	@DisplayName("lightAt : deux observateurs s'additionnent, comme leurs trous dans le voile")
	void lightAtCombinesObservers() {
		var theme = new MazeTheme(Color.BLUE, Color.YELLOW, Color.CYAN, Color.WHITE, 2, 0.4);
		var veil = new LampVeil(theme);
		var a = new Position(300, 300);
		var b = new Position(300 + (int) (RADIUS * 1.6), 300);
		var between = new Position(300 + (int) (RADIUS * 0.8), 300);

		assertThat(veil.lightAt(List.of(a, b), RADIUS, between)).isGreaterThan(veil.lightAt(List.of(a), RADIUS, between));
	}

	@Test
	@DisplayName("un seul observateur : le voile peint directement donne les mêmes pixels que le voile en image")
	void directVeilMatchesImageVeil() {
		var theme = new MazeTheme(Color.BLUE, Color.YELLOW, Color.CYAN, Color.WHITE, 2, 0.4);
		var ladybug = new Position(300, 280);
		var direct = onWhite(g -> new LampVeil(theme).drawDirect(g, SIZE, SIZE, ladybug, RADIUS));
		var withImage = onWhite(g -> new LampVeil(theme).drawWithImage(g, SIZE, SIZE, List.of(ladybug), RADIUS));

		var worst = 0;
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				worst = Math.max(worst, Math.abs((direct.getRGB(x, y) & 0xFF) - (withImage.getRGB(x, y) & 0xFF)));
			}
		}
		assertThat(worst).as("écart maximal de luminosité").isLessThanOrEqualTo(3);
	}

	private static BufferedImage onWhite(java.util.function.Consumer<java.awt.Graphics2D> painter) {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
		var g = image.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, SIZE, SIZE);
		painter.accept(g);
		g.dispose();
		return image;
	}
}
