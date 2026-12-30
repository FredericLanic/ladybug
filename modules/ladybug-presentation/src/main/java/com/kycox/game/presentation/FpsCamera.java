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

/**
 * L'angle de la caméra à la première personne, qui tourne en douceur vers le cap voulu au lieu de
 * pivoter d'un coup quand Ladybug prend un virage (prototype FPS).
 * <p>
 * Le cap « voulu » reste l'une des quatre directions du jeu : c'est lui que les commandes
 * relatives utilisent. Cet objet ne règle que l'angle <b>dessiné</b>. Le temps est donné en
 * paramètre, pour que les tests n'aient pas à attendre.
 */
public final class FpsCamera {
	/** Vitesse de rotation : 450 degrés par seconde, soit un quart de tour en 0,2 seconde. */
	static final double TURN_SPEED = Math.toRadians(450);
	private static final double NANOS_PER_SECOND = 1e9;

	private double angle;
	private long lastNanos;
	private boolean started;

	/**
	 * Fait tourner la caméra vers le cap voulu, par le plus court chemin, à vitesse limitée.
	 *
	 * @param targetAngle cap voulu, en radians (0 = vers l'est, π/2 = vers le sud)
	 * @param nowNanos    l'heure, en nanosecondes ({@code System.nanoTime()})
	 * @return l'angle à dessiner, en radians
	 */
	public double follow(double targetAngle, long nowNanos) {
		if (!started) {
			// première image (ou reprise de la vue FPS) : pas de rotation, on regarde déjà au bon endroit
			started = true;
			angle = targetAngle;
		} else {
			var maxStep = TURN_SPEED * (nowNanos - lastNanos) / NANOS_PER_SECOND;
			// écart dans ]-π, π] : le signe donne le sens le plus court
			var gap = Math.IEEEremainder(targetAngle - angle, 2 * Math.PI);
			angle = Math.abs(gap) <= maxStep ? targetAngle : angle + Math.signum(gap) * maxStep;
		}
		lastNanos = nowNanos;
		return angle;
	}

	/** Oublie l'angle : la prochaine image regarde tout de suite vers le cap voulu. */
	public void reset() {
		started = false;
	}
}
