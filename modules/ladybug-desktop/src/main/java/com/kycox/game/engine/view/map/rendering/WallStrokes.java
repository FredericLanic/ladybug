/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.engine.view.map.rendering;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.kycox.game.engine.view.map.MazeOutline;
import com.kycox.game.tools.GameMainConstants;

/**
 * Les traits des murs d'une case : un côté entier, une moitié de côté ou un arc de coin.
 * Les moitiés de côté servent à prolonger un mur jusqu'à la case voisine ou à fermer un coin
 * du bord du labyrinthe.
 *
 * <p>Étape 7D (autotiling) : une <b>table de règles</b> associe une condition sur la
 * configuration de la case ({@link WallSpot}) à un trait. Toutes les règles sont examinées
 * dans l'ordre de la table : un trait dessiné deux fois n'a pas la même teinte qu'un trait
 * dessiné une fois, les doublons sont donc gardés.</p>
 */
public final class WallStrokes {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final int HALF = BLOCK / 2;

	/** La place d'un trait dans sa case, donnée par le coin haut-gauche (x, y) de celle-ci. */
	@FunctionalInterface
	private interface Placement {
		WallStroke at(int x, int y);
	}

	/** Un segment entre deux points donnés en demi-cases à partir du coin de la case. */
	private static Placement line(int x1, int y1, int x2, int y2) {
		return (x, y) -> new WallStroke.Line(x + x1 * HALF, y + y1 * HALF, x + x2 * HALF, y + y2 * HALF);
	}

	private static Placement arc(int startAngle, int sweepAngle) {
		return (x, y) -> new WallStroke.Arc(x, y, BLOCK, startAngle, sweepAngle);
	}

	private static final Placement LEFT_SIDE = line(0, 0, 0, 2);
	private static final Placement UP_SIDE = line(0, 0, 2, 0);
	private static final Placement RIGHT_SIDE = line(2, 0, 2, 2);
	private static final Placement DOWN_SIDE = line(0, 2, 2, 2);
	private static final Placement ARC_LEFT_UP = arc(90, 90);
	private static final Placement ARC_LEFT_DOWN = arc(270, -90);
	private static final Placement ARC_UP_RIGHT = arc(0, 90);
	private static final Placement ARC_RIGHT_DOWN = arc(270, 90);
	private static final Placement LEFT_TOP_HALF = line(0, 0, 0, 1);
	private static final Placement LEFT_BOTTOM_HALF = line(0, 1, 0, 2);
	private static final Placement RIGHT_TOP_HALF = line(2, 0, 2, 1);
	private static final Placement RIGHT_BOTTOM_HALF = line(2, 1, 2, 2);
	private static final Placement UP_LEFT_HALF = line(0, 0, 1, 0);
	private static final Placement UP_RIGHT_HALF = line(1, 0, 2, 0);
	private static final Placement DOWN_LEFT_HALF = line(0, 2, 1, 2);
	private static final Placement DOWN_RIGHT_HALF = line(1, 2, 2, 2);

	/** Une règle : si la condition est vraie pour la case, elle porte le trait. */
	private record Rule(Predicate<WallSpot> condition, Placement stroke) {
	}

	private static Rule rule(Predicate<WallSpot> condition, Placement stroke) {
		return new Rule(condition, stroke);
	}

	/**
	 * La table de règles, dans l'ordre de dessin.
	 *
	 * <p>Trois familles : les côtés et les coins de la case (règles 1 à 16), puis
	 * les prolongements vers les voisines de droite et de gauche, en haut et en bas
	 * (17 à 24), puis les prolongements vers celles du dessus et du dessous, à gauche
	 * et à droite (25 à 32).</p>
	 */
	private static final List<Rule> RULES = List.of(
			// côtés entiers : un mur isolé, ou un côté du bord du labyrinthe
			rule(s -> s.left() && !s.up() && !s.down() || s.isLeftColumn() && !s.isTopRow() && !s.isBottomRow(), LEFT_SIDE),
			rule(s -> s.up() && !s.left() && !s.right() || s.isTopRow() && !s.isLeftColumn() && !s.isRightColumn(), UP_SIDE),
			rule(s -> s.right() && !s.up() && !s.down() || s.isRightColumn() && !s.isTopRow() && !s.isBottomRow(), RIGHT_SIDE),
			rule(s -> s.down() && !s.left() && !s.right() || s.isBottomRow() && !s.isLeftColumn() && !s.isRightColumn(), DOWN_SIDE),
			// coin gauche-haut, puis demi-côtés des coins et des bords du labyrinthe
			rule(s -> s.left() && s.up() || s.isPixelLeft() && s.isPixelTop(), ARC_LEFT_UP),
			rule(s -> s.left() && s.isPixelTop() || s.isPixelLeft() && s.isPixelBottom(), LEFT_TOP_HALF),
			rule(s -> s.right() && s.isPixelTop() || s.isPixelRight() && s.isPixelBottom(), RIGHT_TOP_HALF),
			rule(s -> s.right() && s.isPixelBottom() || s.isPixelRight() && s.isPixelTop(), RIGHT_BOTTOM_HALF),
			rule(s -> s.left() && s.isPixelBottom() || s.isPixelLeft() && s.isPixelTop(), LEFT_BOTTOM_HALF),
			rule(s -> s.up() && s.isPixelLeft() || s.isPixelRight() && s.isPixelTop(), UP_LEFT_HALF),
			rule(s -> s.down() && s.isPixelLeft() || s.isPixelRight() && s.isPixelBottom(), DOWN_LEFT_HALF),
			rule(s -> s.up() && s.isPixelRight() || s.isPixelLeft() && s.isPixelTop(), UP_RIGHT_HALF),
			rule(s -> s.down() && s.isPixelRight() || s.isPixelLeft() && s.isPixelBottom(), DOWN_RIGHT_HALF),
			// les trois autres coins arrondis
			rule(s -> s.left() && s.down() || s.isPixelLeft() && s.isPixelBottom(), ARC_LEFT_DOWN),
			rule(s -> s.right() && s.up() || s.isPixelRight() && s.isPixelTop(), ARC_UP_RIGHT),
			rule(s -> s.right() && s.down() || s.isPixelRight() && s.isPixelBottom(), ARC_RIGHT_DOWN),
			// prolongements vers la voisine de droite (moitié droite du côté haut, puis du côté bas)
			rule(s -> s.left() && s.up() && s.hasEast() && s.neighbour(1, 0).isBorderUp(), UP_RIGHT_HALF),
			rule(s -> s.up() && s.hasEast() && s.row() > 1 && s.neighbour(1, -1).isBorderLeft(), UP_RIGHT_HALF),
			rule(s -> s.left() && s.down() && s.hasEast() && s.neighbour(1, 0).isBorderDown(), DOWN_RIGHT_HALF),
			rule(s -> s.down() && s.hasEast() && s.hasSouth() && s.neighbour(1, 1).isBorderLeft(), DOWN_RIGHT_HALF),
			// prolongements vers la voisine de gauche (moitié gauche du côté haut, puis du côté bas)
			rule(s -> s.right() && s.up() && s.hasWest() && s.neighbour(-1, 0).isBorderUp(), UP_LEFT_HALF),
			rule(s -> s.up() && s.hasWest() && s.row() > 1 && s.neighbour(-1, -1).isBorderRight(), UP_LEFT_HALF),
			rule(s -> s.right() && s.down() && s.hasWest()
					&& (s.neighbour(-1, 0).isBorderDown() || s.neighbour(-1, 0).isBorderRight()), DOWN_LEFT_HALF),
			rule(s -> s.down() && s.hasWest() && s.hasSouth()
					&& (s.neighbour(-1, 0).isBorderDown() || s.neighbour(-1, 1).isBorderRight()), DOWN_LEFT_HALF),
			// prolongements vers la voisine du dessous (moitié basse du côté droit, puis du côté gauche)
			rule(s -> s.right() && s.up() && s.hasSouth() && s.neighbour(0, 1).isBorderRight(), RIGHT_BOTTOM_HALF),
			rule(s -> s.right() && s.hasSouth() && s.hasEast() && s.neighbour(1, 1).isBorderUp(), RIGHT_BOTTOM_HALF),
			rule(s -> s.left() && s.up() && s.hasSouth() && s.neighbour(0, 1).isBorderLeft(), LEFT_BOTTOM_HALF),
			rule(s -> s.left() && s.hasSouth() && s.hasWest() && s.neighbour(-1, 1).isBorderUp(), LEFT_BOTTOM_HALF),
			// prolongements vers la voisine du dessus (moitié haute du côté droit, puis du côté gauche)
			rule(s -> s.right() && s.down() && s.hasNorth() && s.neighbour(0, -1).isBorderRight(), RIGHT_TOP_HALF),
			rule(s -> s.right() && s.hasNorth() && s.hasEast() && s.neighbour(1, -1).isBorderDown(), RIGHT_TOP_HALF),
			rule(s -> s.left() && s.down() && s.hasNorth() && s.neighbour(0, -1).isBorderLeft(), LEFT_TOP_HALF),
			rule(s -> s.left() && s.hasNorth() && s.hasWest() && s.neighbour(-1, -1).isBorderDown(), LEFT_TOP_HALF));

	private WallStrokes() {
	}

	/**
	 * Les traits d'une case, dans l'ordre de dessin.
	 *
	 * @param outline contour du labyrinthe
	 * @param x       abscisse du coin haut-gauche de la case, en pixels
	 * @param y       ordonnée du coin haut-gauche de la case, en pixels
	 */
	public static List<WallStroke> of(MazeOutline outline, int x, int y) {
		var spot = new WallSpot(outline, x, y);
		var strokes = new ArrayList<WallStroke>();
		for (var rule : RULES) {
			if (rule.condition().test(spot)) {
				strokes.add(rule.stroke().at(x, y));
			}
		}
		return strokes;
	}
}
