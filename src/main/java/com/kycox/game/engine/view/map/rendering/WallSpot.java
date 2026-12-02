package com.kycox.game.engine.view.map.rendering;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.engine.view.map.MazeOutline;
import com.kycox.game.engine.view.map.OutlineBlock;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * La configuration d'une case à dessiner : ses bordures, sa place dans le
 * labyrinthe et ce que font ses voisines. C'est ce que lisent les règles de
 * {@link LinesRendering} pour décider quels traits tracer.
 *
 * <p>Deux repères coexistent, comme dans l'ancien code : la case (en cases :
 * {@link #column()}, {@link #row()}) pour les bords du labyrinthe, et le pixel
 * ({@code x}, {@code y}) pour ses quatre coins, dessinés à part.</p>
 */
final class WallSpot {
	/**
	 * Dernier indice (de 0 à 14) d'une rangée ou d'une colonne : les coins du
	 * labyrinthe sont reconnus pour un labyrinthe de 15 × 15 cases (comportement
	 * historique conservé).
	 */
	private static final int LAST_INDEX = 14;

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
		return x == LAST_INDEX * GameMainConstants.BLOCK_SIZE;
	}

	boolean isPixelTop() {
		return y == 0;
	}

	boolean isPixelBottom() {
		return y == LAST_INDEX * GameMainConstants.BLOCK_SIZE;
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
