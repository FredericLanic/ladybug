package com.kycox.game.engine.view.images;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.awt.Color;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.GameMainConstants;


/** Balancement des fruits : angle borné, fruits hors phase, tige repérée, dessin droit si coupé. */
class FruitSwayTest {
	private static final int SIZE = 46;
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;

	/** Un fruit rouge dont la tige (3 px de large, centrée en x = 30) est tout en haut, à y = 8. */
	private static BufferedImage fruitWithStem() {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		g2d.setColor(Color.RED);
		g2d.fillRect(29, 8, 3, 6);
		g2d.fillOval(15, 12, 24, 24);
		g2d.dispose();
		return image;
	}

	@Test
	@DisplayName("l'angle ne dépasse jamais l'amplitude maximale")
	void angleIsBounded() {
		var max = Math.toRadians(FruitSway.MAX_DEGREES);

		for (var millis = 0L; millis < 10_000; millis += 37) {
			assertThat(Math.abs(FruitSway.angle(millis, 3 * BLOCK, 5 * BLOCK))).isLessThanOrEqualTo(max + 1e-9);
		}
	}

	@Test
	@DisplayName("à l'instant 0, un fruit de la case (0, 0) est droit")
	void straightAtStartOnFirstCell() {
		assertThat(FruitSway.angle(0, 0, 0)).isCloseTo(0, within(1e-9));
	}

	@Test
	@DisplayName("deux fruits de cases différentes ne balancent pas en même temps")
	void fruitsOnDifferentCellsAreOutOfPhase() {
		assertThat(FruitSway.angle(700, 0, 0)).isNotEqualTo(FruitSway.angle(700, BLOCK, 0));
	}

	@Test
	@DisplayName("le balancement se répète à chaque période")
	void angleRepeatsEachPeriod() {
		assertThat(FruitSway.angle(400, BLOCK, BLOCK))
		        .isCloseTo(FruitSway.angle(400 + (long) FruitSway.PERIOD_MILLIS, BLOCK, BLOCK), within(1e-9));
	}

	@Test
	@DisplayName("le point d'attache est le milieu de la ligne la plus haute du fruit")
	void pivotIsTheTopOfTheStem() {
		var pivot = FruitSway.pivot(fruitWithStem());

		assertThat(pivot.getX()).isCloseTo(30.5, within(0.01));
		assertThat(pivot.getY()).isEqualTo(8);
	}

	@Test
	@DisplayName("une image vide s'attache en son centre")
	void emptyImagePivotIsTheCenter() {
		var pivot = FruitSway.pivot(new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB));

		assertThat(pivot.getX()).isEqualTo(SIZE / 2.0);
		assertThat(pivot.getY()).isEqualTo(SIZE / 2.0);
	}

	@Test
	@DisplayName("sans balancement, le fruit est dessiné droit et le Graphics2D n'est pas modifié")
	void drawnStraightWhenNotSwaying() {
		var canvas = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = canvas.createGraphics();
		var transform = g2d.getTransform();

		FruitSway.draw(g2d, fruitWithStem(), 0, 0, false);

		assertThat(g2d.getTransform()).isEqualTo(transform);
		g2d.dispose();
		assertThat(canvas.getRGB(30, 10)).isEqualTo(Color.RED.getRGB());
	}

	@Test
	@DisplayName("avec balancement, le fruit est dessiné et la transformation du Graphics2D est restaurée")
	void swayingRestoresTheTransform() {
		var canvas = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = canvas.createGraphics();
		var transform = g2d.getTransform();

		FruitSway.draw(g2d, fruitWithStem(), 0, 0, true);

		assertThat(g2d.getTransform()).isEqualTo(transform);
		g2d.dispose();
		assertThat(canvas.getRGB(27, 24) >>> 24).isEqualTo(255);
	}
}
