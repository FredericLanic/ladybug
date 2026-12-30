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
package com.kycox.game.presentation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.kycox.game.tools.GameMainConstants;

/**
 * Tests de {@link WallSpot}, la configuration d'une case à dessiner (étape 7D).
 */
class WallSpotTest {
	private static final int B = GameMainConstants.BLOCK_SIZE;

	private static WallSpot spotAt(OutlineFixture fixture, int column, int row) {
		return new WallSpot(fixture.outline(), column * B, row * B);
	}

	@Test
	@DisplayName("les bordures de la case sont celles du contour")
	void bordersComeFromTheOutline() {
		var spot = spotAt(new OutlineFixture().with(5, 5, "LD"), 5, 5);

		assertThat(spot.left()).isTrue();
		assertThat(spot.down()).isTrue();
		assertThat(spot.up()).isFalse();
		assertThat(spot.right()).isFalse();
	}

	@Test
	@DisplayName("la place de la case est lue en cases et en pixels")
	void positionIsReadInBlocksAndPixels() {
		var spot = spotAt(new OutlineFixture(), 3, 7);

		assertThat(spot.column()).isEqualTo(3);
		assertThat(spot.row()).isEqualTo(7);
		assertThat(spot.x()).isEqualTo(3 * B);
		assertThat(spot.y()).isEqualTo(7 * B);
	}

	@Test
	@DisplayName("une case du milieu a quatre voisines et n'est sur aucun bord")
	void middleBlockHasFourNeighbours() {
		var spot = spotAt(new OutlineFixture(), 5, 5);

		assertThat(spot.hasWest()).isTrue();
		assertThat(spot.hasEast()).isTrue();
		assertThat(spot.hasNorth()).isTrue();
		assertThat(spot.hasSouth()).isTrue();
		assertThat(spot.isLeftColumn()).isFalse();
		assertThat(spot.isRightColumn()).isFalse();
		assertThat(spot.isTopRow()).isFalse();
		assertThat(spot.isBottomRow()).isFalse();
	}

	@Test
	@DisplayName("le coin haut-gauche n'a ni voisine à gauche ni au-dessus, et se reconnaît en pixels")
	void topLeftCorner() {
		var spot = spotAt(new OutlineFixture(), 0, 0);

		assertThat(spot.hasWest()).isFalse();
		assertThat(spot.hasNorth()).isFalse();
		assertThat(spot.isLeftColumn()).isTrue();
		assertThat(spot.isTopRow()).isTrue();
		assertThat(spot.isPixelLeft()).isTrue();
		assertThat(spot.isPixelTop()).isTrue();
		assertThat(spot.isPixelRight()).isFalse();
		assertThat(spot.isPixelBottom()).isFalse();
	}

	@Test
	@DisplayName("le coin bas-droit n'a ni voisine à droite ni en dessous, et se reconnaît en pixels")
	void bottomRightCorner() {
		var spot = spotAt(new OutlineFixture(), 14, 14);

		assertThat(spot.hasEast()).isFalse();
		assertThat(spot.hasSouth()).isFalse();
		assertThat(spot.isRightColumn()).isTrue();
		assertThat(spot.isBottomRow()).isTrue();
		assertThat(spot.isPixelRight()).isTrue();
		assertThat(spot.isPixelBottom()).isTrue();
	}

	@ParameterizedTest(name = "largeur {0}")
	@ValueSource(ints = { 15, 17, 19, 21 })
	@DisplayName("les coins en pixels suivent la taille du labyrinthe (7F-0)")
	void pixelCornersFollowTheMazeSize(int width) {
		var fixture = new OutlineFixture(width, 15);

		var last = spotAt(fixture, width - 1, 14);
		var beforeLast = spotAt(fixture, width - 2, 13);

		assertThat(last.isPixelRight()).isTrue();
		assertThat(last.isPixelBottom()).isTrue();
		assertThat(beforeLast.isPixelRight()).isFalse();
		assertThat(beforeLast.isPixelBottom()).isFalse();
	}

	@Test
	@DisplayName("la voisine décalée est lue dans le contour")
	void neighbourIsReadFromTheOutline() {
		var fixture = new OutlineFixture().with(6, 4, "R");
		var spot = spotAt(fixture, 5, 5);

		assertThat(spot.neighbour(1, -1).isBorderRight()).isTrue();
		assertThat(spot.neighbour(-1, 1).isBorderRight()).isFalse();
	}
}
