package com.kycox.game.engine.view.map.rendering;

import java.awt.Graphics2D;

import com.kycox.game.constant.game.GameMainConstants;

/**
 * Un trait que {@link LinesRendering} peut dessiner dans une case : un côté
 * entier, une moitié de côté ou un arc de coin.
 *
 * <p>Chaque trait sait se dessiner à partir du coin haut-gauche (x, y) de la
 * case. Les moitiés de côté servent à prolonger un mur jusqu'à la case voisine
 * ou à fermer un coin du bord du labyrinthe.</p>
 */
enum WallStroke {
	/** Côté gauche entier. */
	LEFT_SIDE((g, x, y, b) -> g.drawLine(x, y, x, y + b)),
	/** Côté haut entier. */
	UP_SIDE((g, x, y, b) -> g.drawLine(x, y, x + b, y)),
	/** Côté droit entier. */
	RIGHT_SIDE((g, x, y, b) -> g.drawLine(x + b, y, x + b, y + b)),
	/** Côté bas entier. */
	DOWN_SIDE((g, x, y, b) -> g.drawLine(x, y + b, x + b, y + b)),
	/** Arc du coin haut-gauche. */
	ARC_LEFT_UP((g, x, y, b) -> g.drawArc(x, y, b, b, 90, 90)),
	/** Arc du coin bas-gauche. */
	ARC_LEFT_DOWN((g, x, y, b) -> g.drawArc(x, y, b, b, 270, -90)),
	/** Arc du coin haut-droit. */
	ARC_UP_RIGHT((g, x, y, b) -> g.drawArc(x, y, b, b, 0, 90)),
	/** Arc du coin bas-droit. */
	ARC_RIGHT_DOWN((g, x, y, b) -> g.drawArc(x, y, b, b, 270, 90)),
	/** Moitié haute du côté gauche. */
	LEFT_TOP_HALF((g, x, y, b) -> g.drawLine(x, y, x, y + b / 2)),
	/** Moitié basse du côté gauche. */
	LEFT_BOTTOM_HALF((g, x, y, b) -> g.drawLine(x, y + b / 2, x, y + b)),
	/** Moitié haute du côté droit. */
	RIGHT_TOP_HALF((g, x, y, b) -> g.drawLine(x + b, y, x + b, y + b / 2)),
	/** Moitié basse du côté droit. */
	RIGHT_BOTTOM_HALF((g, x, y, b) -> g.drawLine(x + b, y + b / 2, x + b, y + b)),
	/** Moitié gauche du côté haut. */
	UP_LEFT_HALF((g, x, y, b) -> g.drawLine(x, y, x + b / 2, y)),
	/** Moitié droite du côté haut. */
	UP_RIGHT_HALF((g, x, y, b) -> g.drawLine(x + b / 2, y, x + b, y)),
	/** Moitié gauche du côté bas. */
	DOWN_LEFT_HALF((g, x, y, b) -> g.drawLine(x, y + b, x + b / 2, y + b)),
	/** Moitié droite du côté bas. */
	DOWN_RIGHT_HALF((g, x, y, b) -> g.drawLine(x + b / 2, y + b, x + b, y + b));

	/** La façon de dessiner le trait : surface, coin haut-gauche et taille de la case. */
	@FunctionalInterface
	private interface Drawing {
		void draw(Graphics2D g2d, int x, int y, int blockSize);
	}

	private final Drawing drawing;

	WallStroke(Drawing drawing) {
		this.drawing = drawing;
	}

	/** Dessine le trait dans la case dont le coin haut-gauche est (x, y). */
	void draw(Graphics2D g2d, int x, int y) {
		drawing.draw(g2d, x, y, GameMainConstants.BLOCK_SIZE);
	}
}
