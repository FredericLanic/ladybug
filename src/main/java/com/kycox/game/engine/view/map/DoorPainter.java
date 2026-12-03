package com.kycox.game.engine.view.map;

import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;

/**
 * Dessine une porte par-dessus le labyrinthe (étape 7 bis.1), quel que soit le
 * style des murs : traits ou tuiles. La porte est donc dessinée par le code, pas
 * par une image de tuile ; l'image des murs, gardée d'un battement à l'autre, n'est
 * pas touchée pendant que la porte glisse.
 *
 * <p>Une porte est une barre qui rentre dans le mur en glissant : elle barre le
 * passage (vertical si le couloir va de gauche à droite, horizontal sinon) sur une
 * longueur de {@code 1 − ouverture} de la case. Ouverte, il reste un cadre discret
 * (deux petits montants) pour qu'on sache où elle est. Fermée, la case garde son
 * mur et reçoit en plus une teinte et la barre entière : légèrement différente d'un mur.</p>
 */
final class DoorPainter {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	/** Épaisseur de la barre, en pixels. */
	private static final int BAR = 14;
	/** Longueur et épaisseur des montants du cadre. */
	private static final int POST_LENGTH = 14;
	private static final int POST_THICKNESS = 4;
	/** Opacité (0 à 255) de la teinte posée sur le mur d'une porte fermée. */
	private static final int TINT_ALPHA = 90;

	private DoorPainter() {
	}

	/**
	 * @param x abscisse du coin haut-gauche de la case, en pixels
	 * @param y ordonnée du coin haut-gauche de la case, en pixels
	 */
	static void draw(Graphics2D g2d, MazeSnapshot maze, DoorSnapshot door, int x, int y, MazeTheme theme) {
		var horizontalPassage = isFree(maze, door.cell(), -1, 0) && isFree(maze, door.cell(), 1, 0);
		var closedPart = 1.0 - Math.max(0.0, Math.min(1.0, door.openness()));
		drawFrame(g2d, horizontalPassage, x, y, theme.doorFrame());
		if (closedPart > 0) {
			tint(g2d, closedPart, x, y, theme.door());
			drawBar(g2d, horizontalPassage, closedPart, x, y, theme);
		}
	}

	private static void tint(Graphics2D g2d, double closedPart, int x, int y, Color door) {
		g2d.setColor(new Color(door.getRed(), door.getGreen(), door.getBlue(), (int) Math.round(TINT_ALPHA * closedPart)));
		g2d.fillRect(x, y, SIZE, SIZE);
	}

	private static void drawBar(Graphics2D g2d, boolean horizontalPassage, double closedPart, int x, int y,
	        MazeTheme theme) {
		var length = (int) Math.round(SIZE * closedPart);
		var barX = horizontalPassage ? x + (SIZE - BAR) / 2 : x;
		var barY = horizontalPassage ? y : y + (SIZE - BAR) / 2;
		var width = horizontalPassage ? BAR : length;
		var height = horizontalPassage ? length : BAR;
		g2d.setColor(theme.door());
		g2d.fillRect(barX, barY, width, height);
		g2d.setColor(theme.doorFrame());
		g2d.drawRect(barX, barY, Math.max(width - 1, 0), Math.max(height - 1, 0));
	}

	/** Deux montants, de part et d'autre du passage, sur les bords de la case. */
	private static void drawFrame(Graphics2D g2d, boolean horizontalPassage, int x, int y, Color color) {
		g2d.setColor(color);
		if (horizontalPassage) {
			var postX = x + (SIZE - BAR) / 2;
			g2d.fillRect(postX, y, POST_LENGTH, POST_THICKNESS);
			g2d.fillRect(postX, y + SIZE - POST_THICKNESS, POST_LENGTH, POST_THICKNESS);
		} else {
			var postY = y + (SIZE - BAR) / 2;
			g2d.fillRect(x, postY, POST_THICKNESS, POST_LENGTH);
			g2d.fillRect(x + SIZE - POST_THICKNESS, postY, POST_THICKNESS, POST_LENGTH);
		}
	}

	private static boolean isFree(MazeSnapshot maze, Position cell, int dx, int dy) {
		var neighbour = maze.cellAt(new Position(cell.x() + dx, cell.y() + dy));
		return neighbour != null && !neighbour.notAccessible();
	}
}
