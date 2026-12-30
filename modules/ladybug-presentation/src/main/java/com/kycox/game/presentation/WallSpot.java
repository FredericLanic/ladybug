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

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * La configuration d'une case à dessiner : ses bordures, sa place dans le
 * labyrinthe et ce que font ses voisines. C'est ce que lisent les règles de
 * {@link WallStrokes} pour décider quels traits tracer.
 *
 * <p>Deux repères coexistent, comme dans l'ancien code : la case (en cases :
 * {@link #column()}, {@link #row()}) pour les bords du labyrinthe, et le pixel
 * ({@code x}, {@code y}) pour ses quatre coins, dessinés à part.</p>
 */
final class WallSpot {
	private final MazeOutline outline;
	private final OutlineBlock block;
	private final Position coordinate;
	private final int x;
	private final int y;

	/**
	 * @param outline contour du labyrinthe
	 * @param x       abscisse du coin haut-gauche de la case, en pixels
	 * @param y       ordonnée du coin haut-gauche de la case, en pixels
	 */
	WallSpot(MazeOutline outline, int x, int y) {
		this.outline = outline;
		this.x = x;
		this.y = y;
		this.block = outline.getBlock(Utils.convertGraphicPointToBlockPoint(new Position(x, y)));
		this.coordinate = block.getCoordinate();
	}

	/** Abscisse du coin haut-gauche de la case, en pixels. */
	int x() {
		return x;
	}

	/** Ordonnée du coin haut-gauche de la case, en pixels. */
	int y() {
		return y;
	}

	// ----- bordures de la case -----

	boolean left() {
		return block.isBorderLeft();
	}

	boolean up() {
		return block.isBorderUp();
	}

	boolean right() {
		return block.isBorderRight();
	}

	boolean down() {
		return block.isBorderDown();
	}

	// ----- place de la case, en cases -----

	int column() {
		return coordinate.x();
	}

	int row() {
		return coordinate.y();
	}

	/** Vrai si la case a une voisine à gauche (elle n'est pas dans la première colonne). */
	boolean hasWest() {
		return column() > 0;
	}

	/** Vrai si la case a une voisine à droite. */
	boolean hasEast() {
		return column() < outline.getNbrBlocksByLine() - 1;
	}

	/** Vrai si la case a une voisine au-dessus. */
	boolean hasNorth() {
		return row() > 0;
	}

	/** Vrai si la case a une voisine en dessous. */
	boolean hasSouth() {
		return row() < outline.getNbrLines() - 1;
	}

	/** Vrai si la case est dans la première rangée. */
	boolean isTopRow() {
		return row() == 0;
	}

	/** Vrai si la case est dans la dernière rangée. */
	boolean isBottomRow() {
		return row() == outline.getNbrLines() - 1;
	}

	/** Vrai si la case est dans la première colonne. */
	boolean isLeftColumn() {
		return column() == 0;
	}

	/** Vrai si la case est dans la dernière colonne. */
	boolean isRightColumn() {
		return column() == outline.getNbrBlocksByLine() - 1;
	}

	// ----- place de la case, en pixels (coins du labyrinthe) -----

	boolean isPixelLeft() {
		return x == 0;
	}

	boolean isPixelRight() {
		return x == (outline.getNbrBlocksByLine() - 1) * GameMainConstants.BLOCK_SIZE;
	}

	boolean isPixelTop() {
		return y == 0;
	}

	boolean isPixelBottom() {
		return y == (outline.getNbrLines() - 1) * GameMainConstants.BLOCK_SIZE;
	}

	// ----- voisines -----

	/**
	 * La case voisine décalée de (dColumn, dRow) cases. À n'appeler qu'après
	 * avoir vérifié qu'elle existe ({@link #hasEast()}, {@link #hasWest()}, etc.).
	 */
	OutlineBlock neighbour(int dColumn, int dRow) {
		return outline.getBlock(new Position(column() + dColumn, row() + dRow));
	}
}
