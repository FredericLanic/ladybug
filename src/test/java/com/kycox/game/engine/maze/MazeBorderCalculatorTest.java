package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class MazeBorderCalculatorTest {

	/** Grille de test : {@code #} = mur, {@code .} = case libre. */
	private static MazeBorderCalculator of(String... rows) {
		return new MazeBorderCalculator(rows[0].length(), rows.length,
		        p -> rows[p.y()].charAt(p.x()) == '#');
	}

	@Test
	@DisplayName("Une case libre entourée de cases libres n'a aucune bordure")
	void openCellInTheMiddleHasNoBorder() {
		var calc = of("...", "...", "...");
		assertThat(calc.bordersOf(new Position(1, 1))).isEmpty();
	}

	@Test
	@DisplayName("Un coin de la grille a une bordure vers l'extérieur de chaque côté")
	void cornerHasTwoOutsideBorders() {
		var calc = of("...", "...", "...");
		assertThat(calc.bordersOf(new Position(0, 0))).containsExactlyInAnyOrder(Border.LEFT, Border.UP);
		assertThat(calc.bordersOf(new Position(2, 2))).containsExactlyInAnyOrder(Border.RIGHT, Border.DOWN);
	}

	@Test
	@DisplayName("Un mur isolé a une bordure vers chacun de ses voisins libres")
	void isolatedWallBordersEveryOpenNeighbour() {
		var calc = of("...", ".#.", "...");
		assertThat(calc.bordersOf(new Position(1, 1))).isEqualTo(EnumSet.allOf(Border.class));
	}

	@Test
	@DisplayName("Les cases libres voisines d'un mur ont la bordure du côté du mur")
	void openNeighboursBorderTheWall() {
		var calc = of("...", ".#.", "...");
		assertThat(calc.bordersOf(new Position(1, 0))).containsExactlyInAnyOrder(Border.UP, Border.DOWN);
		assertThat(calc.bordersOf(new Position(0, 1))).containsExactlyInAnyOrder(Border.LEFT, Border.RIGHT);
	}

	@Test
	@DisplayName("Entre deux murs voisins, il n'y a pas de bordure")
	void noBorderBetweenTwoWalls() {
		var calc = of(".....", ".###.", ".....");
		assertThat(calc.bordersOf(new Position(2, 1)))
		        .containsExactlyInAnyOrder(Border.UP, Border.DOWN);
	}

	@Test
	@DisplayName("La bordure est symétrique : à droite de A, c'est à gauche de B")
	void bordersAreSymmetric() {
		var calc = of("..#.", "#...", "..#.", ".#..");
		for (var y = 0; y < 4; y++) {
			for (var x = 0; x < 4; x++) {
				var here = new Position(x, y);
				for (var side : calc.bordersOf(here)) {
					var other = new Position(x + side.dx(), y + side.dy());
					if (other.x() >= 0 && other.x() < 4 && other.y() >= 0 && other.y() < 4) {
						assertThat(calc.bordersOf(other)).as("voisine de %s côté %s", here, side)
						        .contains(side.opposite());
					}
				}
			}
		}
	}
}
