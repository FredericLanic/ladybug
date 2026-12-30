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
import static org.assertj.core.api.Assertions.within;

import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.presentation.RayCaster.Face;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.testutil.Mazes;
import com.kycox.game.tools.Position;

/**
 * Le moteur de rayons du prototype FPS : distances, face touchée et position sur le mur,
 * dans une pièce de 5 × 5 cases dont les calculs se font à la main.
 */
class RayCasterTest {
	private static final int SIZE = 5;
	private static final double EPSILON = 1e-9;

	/** Une pièce vide dont seuls les bords extérieurs sont des murs, modifiable case par case. */
	private static MazeSnapshot room(UnaryOperator<CellSnapshot> change) {
		return Mazes.room(SIZE, change);
	}

	private static MazeSnapshot emptyRoom() {
		return Mazes.emptyRoom(SIZE);
	}

	/** Remplace la case (x, y) selon la modification donnée, les autres restent telles quelles. */
	private static UnaryOperator<CellSnapshot> only(int x, int y, UnaryOperator<CellSnapshot> change) {
		return cell -> cell.coordinate().equals(new Position(x, y)) ? change.apply(cell) : cell;
	}

	private static CellSnapshot withBorderRight(CellSnapshot c) {
		return new CellSnapshot(c.coordinate(), c.borderLeft(), c.borderUp(), true, c.borderDown(), c.notAccessible(),
		        false, false, false, false, 0);
	}

	private static CellSnapshot notAccessible(CellSnapshot c) {
		return new CellSnapshot(c.coordinate(), c.borderLeft(), c.borderUp(), c.borderRight(), c.borderDown(), true,
		        false, false, false, false, 0);
	}

	@Test
	@DisplayName("Depuis le centre, chaque direction cardinale touche le mur extérieur à 2,5 cases")
	void cardinalDirectionsHitOuterWalls() {
		var maze = emptyRoom();

		var east = RayCaster.cast(maze, 2.5, 2.5, 0);
		var south = RayCaster.cast(maze, 2.5, 2.5, Math.PI / 2);
		var west = RayCaster.cast(maze, 2.5, 2.5, Math.PI);
		var north = RayCaster.cast(maze, 2.5, 2.5, -Math.PI / 2);

		assertThat(east.distance()).isCloseTo(2.5, within(EPSILON));
		assertThat(east.face()).isEqualTo(Face.WEST);
		assertThat(south.distance()).isCloseTo(2.5, within(EPSILON));
		assertThat(south.face()).isEqualTo(Face.NORTH);
		assertThat(west.distance()).isCloseTo(2.5, within(EPSILON));
		assertThat(west.face()).isEqualTo(Face.EAST);
		assertThat(north.distance()).isCloseTo(2.5, within(EPSILON));
		assertThat(north.face()).isEqualTo(Face.SOUTH);
	}

	@Test
	@DisplayName("La position sur le mur est la fraction de case touchée")
	void wallOffsetIsTheFractionOfTheCell() {
		var hit = RayCaster.cast(emptyRoom(), 2.25, 2.5, 0);

		assertThat(hit.wallOffset()).isCloseTo(0.5, within(EPSILON));
	}

	@Test
	@DisplayName("Un rayon oblique traverse plusieurs cases avant le mur (DDA)")
	void obliqueRayCrossesSeveralCells() {
		// de (0,5 ; 2,5) vers l'est, en montant de 0,2 par case : le mur est à 4,5 cases en x
		var angle = Math.atan(0.2);

		var hit = RayCaster.cast(emptyRoom(), 0.5, 2.5, angle);

		assertThat(hit.distance()).isCloseTo(4.5 * Math.sqrt(1.04), within(EPSILON));
		assertThat(hit.face()).isEqualTo(Face.WEST);
		assertThat(hit.wallOffset()).isCloseTo(0.4, within(EPSILON));
	}

	@Test
	@DisplayName("Un bord de case à l'intérieur de la pièce arrête le rayon")
	void innerBorderStopsTheRay() {
		var maze = room(only(2, 2, RayCasterTest::withBorderRight));

		var hit = RayCaster.cast(maze, 2.5, 2.5, 0);

		assertThat(hit.distance()).isCloseTo(0.5, within(EPSILON));
		assertThat(hit.face()).isEqualTo(Face.WEST);
	}

	@Test
	@DisplayName("Le mur est vu aussi quand le bord n'est noté que sur la case d'arrivée")
	void borderOnTheNeighbourCellIsEnough() {
		var maze = room(only(3, 2, c -> new CellSnapshot(c.coordinate(), true, false, false, false, false, false,
		        false, false, false, 0)));

		var hit = RayCaster.cast(maze, 2.5, 2.5, 0);

		assertThat(hit.distance()).isCloseTo(0.5, within(EPSILON));
	}

	@Test
	@DisplayName("Une case de mur (non accessible) arrête le rayon")
	void notAccessibleCellStopsTheRay() {
		var maze = room(only(3, 2, RayCasterTest::notAccessible));

		var hit = RayCaster.cast(maze, 2.5, 2.5, 0);

		assertThat(hit.distance()).isCloseTo(0.5, within(EPSILON));
		assertThat(hit.face()).isEqualTo(Face.WEST);
	}

	@Test
	@DisplayName("Hors du labyrinthe, la distance est nulle")
	void originOutsideTheMazeGivesZero() {
		var hit = RayCaster.cast(emptyRoom(), -1.5, 2.5, 0);

		assertThat(hit.distance()).isZero();
	}
}
