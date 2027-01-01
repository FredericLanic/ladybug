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
package com.kycox.game.libgdx;

/**
 * Une musique en boucle, donnée en un flux continu d'échantillons mono : le rebouclage et le passage
 * d'une boucle à une autre se font sans trou. La position est celle du prochain échantillon à donner.
 * Cette classe n'est pas faite pour être partagée entre plusieurs fils sans verrou.
 */
final class LoopStream {
	static final int SAMPLES_PER_SECOND = 44_100;

	/** La boucle en cours ; {@code null} quand le flux se tait. */
	private short[] loop;
	private int next;

	/**
	 * Remplace la boucle en cours par celle-ci.
	 *
	 * @param fromSeconds l'endroit de la boucle d'où partir ; au-delà de sa fin, on continue au tour suivant
	 * @throws IllegalArgumentException si la boucle est vide
	 */
	void start(short[] samples, float fromSeconds) {
		if (samples.length == 0) {
			throw new IllegalArgumentException("an empty loop cannot be played");
		}
		loop = samples;
		next = Math.floorMod(Math.round(fromSeconds * SAMPLES_PER_SECOND), samples.length);
	}

	void stop() {
		loop = null;
		next = 0;
	}

	/**
	 * Remplit tout le morceau avec la suite de la boucle.
	 *
	 * @return faux quand le flux se tait ; le morceau reste alors tel quel
	 */
	boolean fill(short[] chunk) {
		if (loop == null) {
			return false;
		}
		var filled = 0;
		while (filled < chunk.length) {
			var count = Math.min(chunk.length - filled, loop.length - next);
			System.arraycopy(loop, next, chunk, filled, count);
			filled += count;
			next = (next + count) % loop.length;
		}
		return true;
	}

	/** @return 0 quand le flux se tait */
	float positionSeconds() {
		return (float) next / SAMPLES_PER_SECOND;
	}
}
