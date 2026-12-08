package com.kycox.game.tools;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Point;

import org.junit.jupiter.api.Test;

/**
 * {@link Position} (étape 4.3) : une valeur immuable, qui calcule comme
 * {@code java.awt.Point} pour que le jeu ne change pas.
 */
class PositionTest {

	@Test
	void translateReturnsANewPositionAndLeavesTheOriginalUntouched() {
		var zero = new Position(0, 0);

		var moved = zero.translate(3, -2);

		assertThat(moved).isEqualTo(new Position(3, -2));
		assertThat(zero).isEqualTo(new Position(0, 0)); // D21 : la constante ne bouge plus
	}

	@Test
	void turnedLeftGoesUpLeftDownRightAndBackUp() {
		var up = GameMainConstants.POINT_UP;
		var left = up.turnedLeft();
		var down = left.turnedLeft();
		var right = down.turnedLeft();

		assertThat(left).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(down).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(right).isEqualTo(GameMainConstants.POINT_RIGHT);
		assertThat(right.turnedLeft()).isEqualTo(up);
	}

	@Test
	void turnedRightIsTheReverseOfTurnedLeft() {
		for (var direction : new Position[] { GameMainConstants.POINT_UP, GameMainConstants.POINT_LEFT,
		        GameMainConstants.POINT_DOWN, GameMainConstants.POINT_RIGHT }) {
			assertThat(direction.turnedLeft().turnedRight()).isEqualTo(direction);
		}
		assertThat(GameMainConstants.POINT_UP.turnedRight()).isEqualTo(GameMainConstants.POINT_RIGHT);
	}

	@Test
	void oppositeIsAHalfTurn() {
		assertThat(GameMainConstants.POINT_UP.opposite()).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(GameMainConstants.POINT_LEFT.opposite()).isEqualTo(GameMainConstants.POINT_RIGHT);
		assertThat(GameMainConstants.POINT_LEFT.opposite()).isEqualTo(GameMainConstants.POINT_LEFT.turnedLeft().turnedLeft());
	}

	@Test
	void twoPositionsWithTheSameCoordinatesAreEqual() {
		assertThat(new Position(6, 4)).isEqualTo(new Position(6, 4)).hasSameHashCodeAs(new Position(6, 4));
	}

	@Test
	void distanceIsComputedExactlyLikeAwtPoint() {
		// les fantômes comparent des distances : le moindre écart changerait leurs choix
		int[][] cases = { { 0, 0, 3, 4 }, { 48, 96, 240, 0 }, { -5, 7, 13, -11 }, { 1, 1, 1, 1 } };
		for (int[] c : cases) {
			var expected = new Point(c[0], c[1]).distance(new Point(c[2], c[3]));

			assertThat(new Position(c[0], c[1]).distance(new Position(c[2], c[3]))).isEqualTo(expected);
		}
	}
}
