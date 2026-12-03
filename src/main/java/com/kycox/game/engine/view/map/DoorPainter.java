package com.kycox.game.engine.view.map;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;

/**
 * Dessine une porte par-dessus le labyrinthe (étape 7 bis.1). Le dessin est discret
 * et s'estompe à mesure que la porte s'ouvre ; ouverte, il n'en reste rien.
 *
 * <ul>
 *   <li><b>Rendu en tuiles</b> : la case de la porte, qui est un mur, est très
 *   légèrement teintée.</li>
 *   <li><b>Rendu en traits</b> : une ligne fine et discrète, de la couleur des traits
 *   tirée vers le violet, sur chacun des deux côtés du passage, là où Ladybug peut
 *   passer.</li>
 * </ul>
 *
 * <p>C'est le code qui dessine, pas une image de tuile : le même dessin sert pour les
 * trois rendus en tuiles, et l'image des murs, gardée d'un battement à l'autre, n'est
 * pas touchée pendant que la porte s'ouvre.</p>
 */
final class DoorPainter {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	/** Opacité maximale (0 à 255) de la teinte posée sur la tuile d'une porte fermée : très légère. */
	private static final int TINT_ALPHA = 55;
	/** Épaisseur des lignes du rendu en traits, en pixels. */
	private static final float LINE_WIDTH = 3f;
	/** Opacité maximale (0 à 255) des lignes d'une porte fermée : visibles contre les murs en traits, sans dominer. */
	private static final int LINE_ALPHA = 190;
	/** Retrait des lignes par rapport au bord de la case, pour qu'elles ne se confondent pas avec le mur. */
	private static final int LINE_INSET = 2;
	/** Opacité maximale de la teinte d'une porte qui clignote (le haut de la pulsation). */
	private static final int BLINK_TINT_ALPHA = 150;
	/** Opacité maximale des lignes d'une porte qui clignote. */
	private static final int BLINK_LINE_ALPHA = 255;
	/** Durée d'une pulsation : 500 ms, soit 2 par seconde. */
	private static final double BLINK_PERIOD_MS = 500.0;

	private DoorPainter() {
	}

	/**
	 * @param x abscisse du coin haut-gauche de la case, en pixels
	 * @param y ordonnée du coin haut-gauche de la case, en pixels
	 */
	static void draw(Graphics2D g2d, MazeSnapshot maze, DoorSnapshot door, int x, int y, MazeTheme theme,
	        LevelRendering levelRendering) {
		draw(g2d, maze, door, x, y, theme, levelRendering, 0L);
	}

	/**
	 * Comme ci-dessus ; une porte dont un personnage à pouvoir s'approche pulse
	 * ({@link #pulse(long)}) entre sa teinte de repos et une teinte plus marquée.
	 *
	 * @param nowMs l'heure, en millisecondes : elle donne la phase de la pulsation
	 */
	static void draw(Graphics2D g2d, MazeSnapshot maze, DoorSnapshot door, int x, int y, MazeTheme theme,
	        LevelRendering levelRendering, long nowMs) {
		var blink = door.approached() ? pulse(nowMs) : 0.0;
		var closedPart = 1.0 - Math.max(0.0, Math.min(1.0, door.openness()));
		if (closedPart <= 0) {
			return;
		}
		if (levelRendering == LevelRendering.LINES_RENDERING) {
			var horizontalPassage = isHorizontalPassage(maze, door.cell());
			drawSideLines(g2d, horizontalPassage, closedPart, blink, x, y, theme.doorLine());
		} else {
			tint(g2d, closedPart, blink, x, y, theme.door());
		}
	}

	/** La pulsation, de 0 (repos) à 1 (le plus marqué), 2 fois par seconde. */
	static double pulse(long nowMs) {
		return 0.5 - 0.5 * Math.cos(2 * Math.PI * nowMs / BLINK_PERIOD_MS);
	}

	private static void tint(Graphics2D g2d, double closedPart, double blink, int x, int y, Color door) {
		var alpha = TINT_ALPHA + (BLINK_TINT_ALPHA - TINT_ALPHA) * blink;
		g2d.setColor(withAlpha(door, (int) Math.round(alpha * closedPart)));
		g2d.fillRect(x, y, SIZE, SIZE);
	}

	/** Une ligne sur chacun des deux côtés de la case par où l'on passe. */
	private static void drawSideLines(Graphics2D g2d, boolean horizontalPassage, double closedPart, double blink,
	        int x, int y, Color door) {
		var previousStroke = g2d.getStroke();
		g2d.setStroke(new BasicStroke(LINE_WIDTH));
		var alpha = LINE_ALPHA + (BLINK_LINE_ALPHA - LINE_ALPHA) * blink;
		g2d.setColor(withAlpha(door, (int) Math.round(alpha * closedPart)));
		if (horizontalPassage) {
			g2d.drawLine(x + LINE_INSET, y, x + LINE_INSET, y + SIZE);
			g2d.drawLine(x + SIZE - LINE_INSET, y, x + SIZE - LINE_INSET, y + SIZE);
		} else {
			g2d.drawLine(x, y + LINE_INSET, x + SIZE, y + LINE_INSET);
			g2d.drawLine(x, y + SIZE - LINE_INSET, x + SIZE, y + SIZE - LINE_INSET);
		}
		g2d.setStroke(previousStroke);
	}

	private static Color withAlpha(Color color, int alpha) {
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
	}

	/** Le passage va de gauche à droite si les cases à gauche et à droite sont libres (sinon de haut en bas). */
	private static boolean isHorizontalPassage(MazeSnapshot maze, Position cell) {
		return isFree(maze, cell, -1, 0) && isFree(maze, cell, 1, 0);
	}

	private static boolean isFree(MazeSnapshot maze, Position cell, int dx, int dy) {
		var neighbour = maze.cellAt(new Position(cell.x() + dx, cell.y() + dy));
		return neighbour != null && !neighbour.notAccessible();
	}
}
