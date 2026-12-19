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
package com.kycox.game.engine.view.fps;

import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;

/**
 * Lance un rayon dans le labyrinthe et dit où il touche un mur : c'est le moteur du
 * rendu à la première personne (prototype FPS).
 * <p>
 * Le rayon avance de case en case avec l'algorithme « DDA » : à chaque pas, on passe
 * à la case voisine que le rayon atteint en premier, et on regarde si un mur la sépare
 * de la case qu'on quitte. Dans Ladybug les murs sont des <b>bords de cases</b> (et non
 * des cases pleines), donc on teste {@link CellSnapshot#borderLeft()} et ses trois
 * semblables des deux côtés du passage, ainsi que {@link CellSnapshot#notAccessible()}.
 * <p>
 * Les coordonnées sont en <b>cases</b> (nombres décimaux) : {@code x} vers la droite,
 * {@code y} vers le bas, l'angle est en radians (0 = vers l'est, π/2 = vers le sud).
 * Les portes et les zones cachées ne sont pas encore prises en compte.
 */
public final class RayCaster {

	/** Face du mur touchée par le rayon (le côté du mur que l'on voit). */
	public enum Face {
		/** Le rayon va vers l'est et touche la face ouest d'un mur. */
		WEST,
		/** Le rayon va vers l'ouest et touche la face est d'un mur. */
		EAST,
		/** Le rayon va vers le sud et touche la face nord d'un mur. */
		NORTH,
		/** Le rayon va vers le nord et touche la face sud d'un mur. */
		SOUTH
	}

	/**
	 * Le mur touché par un rayon.
	 *
	 * @param distance   distance entre l'origine et le mur, en cases (le long du rayon)
	 * @param face       face du mur que l'on voit
	 * @param wallOffset position du point touché le long du mur, entre 0 et 1 (sert à
	 *                   dessiner une texture ou à ombrer le mur)
	 */
	public record Hit(double distance, Face face, double wallOffset) {
	}

	private RayCaster() {
	}

	/**
	 * Lance un rayon depuis un point et renvoie le premier mur rencontré.
	 *
	 * @param maze    labyrinthe (ses bords extérieurs sont considérés comme des murs)
	 * @param originX abscisse de départ, en cases
	 * @param originY ordonnée de départ, en cases
	 * @param angle   direction du rayon, en radians
	 * @return le mur touché ; distance 0 si le point de départ est hors du labyrinthe
	 */
	public static Hit cast(MazeSnapshot maze, double originX, double originY, double angle) {
		var cellX = (int) Math.floor(originX);
		var cellY = (int) Math.floor(originY);
		if (maze.cellAt(new Position(cellX, cellY)) == null) {
			return new Hit(0, Face.NORTH, 0);
		}
		var dirX = StrictMath.cos(angle);
		var dirY = StrictMath.sin(angle);
		// distance à parcourir le long du rayon pour traverser une case entière
		var deltaX = dirX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dirX);
		var deltaY = dirY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dirY);
		var stepX = dirX < 0 ? -1 : 1;
		var stepY = dirY < 0 ? -1 : 1;
		// distance jusqu'à la première frontière verticale (X) et horizontale (Y)
		var sideX = (dirX < 0 ? originX - cellX : cellX + 1 - originX) * deltaX;
		var sideY = (dirY < 0 ? originY - cellY : cellY + 1 - originY) * deltaY;
		// la boucle se termine toujours : hors du labyrinthe, c'est un mur
		while (true) {
			var movesInX = sideX < sideY;
			var nextX = movesInX ? cellX + stepX : cellX;
			var nextY = movesInX ? cellY : cellY + stepY;
			var distance = movesInX ? sideX : sideY;
			if (isBlocked(maze, cellX, cellY, nextX, nextY)) {
				return movesInX ? new Hit(distance, stepX > 0 ? Face.WEST : Face.EAST, fraction(originY + distance * dirY))
				        : new Hit(distance, stepY > 0 ? Face.NORTH : Face.SOUTH, fraction(originX + distance * dirX));
			}
			cellX = nextX;
			cellY = nextY;
			if (movesInX) {
				sideX += deltaX;
			} else {
				sideY += deltaY;
			}
		}
	}

	private static double fraction(double value) {
		return value - Math.floor(value);
	}

	/** Vrai si un mur (ou le bord du labyrinthe) sépare la case de départ de la case voisine. */
	private static boolean isBlocked(MazeSnapshot maze, int fromX, int fromY, int toX, int toY) {
		var from = maze.cellAt(new Position(fromX, fromY));
		var to = maze.cellAt(new Position(toX, toY));
		if (to == null || to.notAccessible()) {
			return true;
		}
		if (toX > fromX) {
			return from.borderRight() || to.borderLeft();
		}
		if (toX < fromX) {
			return from.borderLeft() || to.borderRight();
		}
		if (toY > fromY) {
			return from.borderDown() || to.borderUp();
		}
		return from.borderUp() || to.borderDown();
	}
}
