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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * La rotation fluide de la caméra FPS : vitesse limitée, plus court chemin, sans dépassement.
 */
class FpsCameraTest {
	private static final double EPSILON = 1e-9;
	private static final long SECOND = 1_000_000_000L;
	private static final double NORTH = -Math.PI / 2;
	private static final double EAST = 0;
	private static final double SOUTH = Math.PI / 2;

	private final FpsCamera camera = new FpsCamera();

	/** Écart d'angle le plus court entre deux angles, en radians (toujours positif). */
	private static double gap(double a, double b) {
		return Math.abs(Math.IEEEremainder(a - b, 2 * Math.PI));
	}

	@Test
	@DisplayName("La première image regarde tout de suite vers le cap voulu")
	void firstFrameLooksStraightAtTheTarget() {
		assertThat(camera.follow(SOUTH, 0)).isEqualTo(SOUTH);
	}

	@Test
	@DisplayName("Sans changement de cap, l'angle ne bouge pas")
	void sameTargetStaysPut() {
		camera.follow(EAST, 0);

		assertThat(camera.follow(EAST, SECOND)).isEqualTo(EAST);
	}

	@Test
	@DisplayName("Un quart de tour demande du temps : 0,1 seconde donne 45 degrés sur 90")
	void aQuarterTurnTakesTime() {
		camera.follow(EAST, 0);

		var angle = camera.follow(SOUTH, SECOND / 10);

		assertThat(angle).isCloseTo(Math.toRadians(45), within(EPSILON));
	}

	@Test
	@DisplayName("Le quart de tour finit pile sur le cap, sans le dépasser")
	void theTurnEndsExactlyOnTheTarget() {
		camera.follow(EAST, 0);
		camera.follow(SOUTH, SECOND / 10); // 45 degrés faits, 45 restants

		// 0,25 seconde de plus permettrait 112 degrés : le cap est atteint et la caméra s'y arrête
		assertThat(camera.follow(SOUTH, SECOND / 10 + SECOND / 4)).isEqualTo(SOUTH);
		assertThat(camera.follow(SOUTH, 2 * SECOND)).isEqualTo(SOUTH);
	}

	@Test
	@DisplayName("Une longue pause (le jeu en pause) ne fait pas dépasser le cap")
	void aLongPauseDoesNotOvershoot() {
		camera.follow(EAST, 0);

		assertThat(camera.follow(NORTH, 60 * SECOND)).isEqualTo(NORTH);
	}

	@Test
	@DisplayName("La caméra prend le chemin le plus court, même en passant de 170 à -170 degrés")
	void takesTheShortestWay() {
		var from = Math.toRadians(170);
		var to = Math.toRadians(-170);
		camera.follow(from, 0);

		var angle = camera.follow(to, SECOND / 45); // 10 degrés de rotation (à la nanoseconde près)

		// l'écart au cap voulu est passé de 20 à 10 degrés : on a tourné dans le bon sens
		assertThat(gap(angle, to)).isCloseTo(Math.toRadians(10), within(1e-6));
	}

	@Test
	@DisplayName("Un demi-tour se fait aussi, en deux fois plus de temps")
	void aHalfTurnTakesTwiceAsLong() {
		camera.follow(EAST, 0);

		var halfWay = camera.follow(Math.PI, SECOND / 5);

		assertThat(gap(halfWay, Math.PI)).isCloseTo(Math.PI / 2, within(EPSILON));
		assertThat(camera.follow(Math.PI, SECOND / 5 + SECOND / 4)).isEqualTo(Math.PI);
	}

	@Test
	@DisplayName("Après un reset, la caméra se remet tout de suite au bon cap")
	void resetSnapsToTheTarget() {
		camera.follow(EAST, 0);
		camera.reset();

		assertThat(camera.follow(NORTH, 1)).isEqualTo(NORTH);
	}
}
