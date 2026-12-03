package com.kycox.game.engine.view.map;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Set;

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
 *   légèrement teintée ; la teinte ne touche que le dessin de la tuile, pas son noir.</li>
 *   <li><b>Rendu en traits</b> : un pointillé violet de chaque côté de la porte. Côté couloir
 *   ouvert (à gauche ou en haut), il se pose sur le trait bleu du mur, qui continue ; de l'autre
 *   côté, il remplace le trait plein. Rien n'est ajouté dans le couloir ; dès que la porte est
 *   franchissable (ouverte à moitié ou plus), il n'en reste rien.</li>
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
	/** Luminosité (0 à 255) en dessous de laquelle un pixel de la tuile (noir, creux des pierres) ne reçoit aucune teinte. */
	private static final int NO_TINT_BELOW = 70;
	/** Luminosité (0 à 255) à partir de laquelle un pixel de la tuile reçoit toute la teinte. */
	private static final int FULL_TINT_FROM = 140;
	/** Longueur d'un tiret puis d'un blanc du pointillé, en pixels. */
	private static final float[] DASH = { 6f, 5f };
	/** Retrait du pointillé aux deux bouts de la face, pour ne pas toucher les coins arrondis du mur. */
	private static final int FACE_END_INSET = 4;
	/** Ouverture à partir de laquelle la porte laisse passer : ce n'est plus un mur. */
	private static final double PASSABLE_FROM = 0.5;
	/** Opacité maximale (0 à 255) des lignes d'une porte fermée : visibles contre les murs en traits, sans dominer. */
	private static final int LINE_ALPHA = 190;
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
		draw(g2d, maze, door, x, y, theme, levelRendering, nowMs, Set.of());
	}

	/**
	 * Comme ci-dessus ; du côté d'une zone cachée que personne ne révèle, le labyrinthe est dessiné
	 * en mur plein : la ligne de ce côté flotterait dans le mur, on ne la trace pas.
	 *
	 * @param revealed les cases cachées révélées par un personnage qui est dans la zone
	 */
	static void draw(Graphics2D g2d, MazeSnapshot maze, DoorSnapshot door, int x, int y, MazeTheme theme,
	        LevelRendering levelRendering, long nowMs, Set<Position> revealed) {
		draw(g2d, maze, door, x, y, theme, levelRendering, nowMs, revealed, null);
	}

	/**
	 * Comme ci-dessus ; en rendu en tuiles, la teinte suit le masque de la tuile ({@link #tintMask}).
	 *
	 * @param tileMask le masque de teinte de la tuile ; {@code null} pour teinter toute la case
	 */
	static void draw(Graphics2D g2d, MazeSnapshot maze, DoorSnapshot door, int x, int y, MazeTheme theme,
	        LevelRendering levelRendering, long nowMs, Set<Position> revealed, BufferedImage tileMask) {
		var blink = door.approached() ? pulse(nowMs) : 0.0;
		var closedPart = 1.0 - Math.max(0.0, Math.min(1.0, door.openness()));
		if (closedPart <= 0) {
			return;
		}
		if (levelRendering == LevelRendering.LINES_RENDERING) {
			var horizontalPassage = isHorizontalPassage(maze, door.cell());
			var first = horizontalPassage ? door.cell().translate(-1, 0) : door.cell().translate(0, -1);
			var second = horizontalPassage ? door.cell().translate(1, 0) : door.cell().translate(0, 1);
			if (door.openness() < PASSABLE_FROM) {
				drawDashedFaces(g2d, horizontalPassage, closedPart, blink, x, y, theme,
				        isShown(maze, first, revealed), isShown(maze, second, revealed));
			}
		} else {
			tint(g2d, closedPart, blink, x, y, theme.door(), tileMask);
		}
	}

	/** La pulsation, de 0 (repos) à 1 (le plus marqué), 2 fois par seconde. */
	static double pulse(long nowMs) {
		return 0.5 - 0.5 * Math.cos(2 * Math.PI * nowMs / BLINK_PERIOD_MS);
	}

	private static void tint(Graphics2D g2d, double closedPart, double blink, int x, int y, Color door,
	        BufferedImage tileMask) {
		var alpha = TINT_ALPHA + (BLINK_TINT_ALPHA - TINT_ALPHA) * blink;
		if (tileMask == null) {
			g2d.setColor(withAlpha(door, (int) Math.round(alpha * closedPart)));
			g2d.fillRect(x, y, SIZE, SIZE);
			return;
		}
		// la teinte ne se pose que sur le dessin de la tuile : le masque est opaque là où elle dessine, transparent sur son noir
		var composite = g2d.getComposite();
		g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (alpha * closedPart / 255.0)));
		g2d.drawImage(tileMask, x, y, null);
		g2d.setComposite(composite);
	}

	/**
	 * Le masque de teinte d'une tuile : une image de la couleur de la teinte, opaque là où la tuile est
	 * dessinée et transparente là où elle est noire ou vide (progressif entre les deux, pour ne pas
	 * découper un bord dur). Sans lui, la teinte mettrait aussi en avant le noir de la tuile.
	 *
	 * @param tile la tuile de la case de la porte, dessinée sur fond transparent
	 * @param tint la couleur de la teinte
	 */
	static BufferedImage tintMask(BufferedImage tile, Color tint) {
		var mask = new BufferedImage(tile.getWidth(), tile.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (var py = 0; py < tile.getHeight(); py++) {
			for (var px = 0; px < tile.getWidth(); px++) {
				var argb = tile.getRGB(px, py);
				// luminosité telle qu'on la voit : un pixel clair mais presque transparent (bord adouci) se voit sombre
				var brightest = Math.max((argb >> 16) & 0xFF, Math.max((argb >> 8) & 0xFF, argb & 0xFF));
				var seen = brightest * (argb >>> 24) / 255.0;
				var ramp = (seen - NO_TINT_BELOW) / (FULL_TINT_FROM - NO_TINT_BELOW);
				var coverage = Math.max(0.0, Math.min(1.0, ramp));
				mask.setRGB(px, py, ((int) Math.round(coverage * 255) << 24) | (tint.getRGB() & 0xFFFFFF));
			}
		}
		return mask;
	}

	/** La case voisine se voit-elle ? Non si elle est dans une zone cachée que personne ne révèle. */
	private static boolean isShown(MazeSnapshot maze, Position neighbour, Set<Position> revealed) {
		return !maze.hiddenCells().contains(neighbour) || revealed.contains(neighbour);
	}

	/**
	 * Le trait du mur de chaque côté de la porte (là où Ladybug passe) devient un pointillé violet :
	 * on efface le trait plein du mur, puis on trace le pointillé au même endroit.
	 */
	private static void drawDashedFaces(Graphics2D g2d, boolean horizontalPassage, double closedPart, double blink,
	        int x, int y, MazeTheme theme, boolean drawFirst, boolean drawSecond) {
		var previousStroke = g2d.getStroke();
		// en murs « tube », le trait du mur est large (bord sombre de 4 épaisseurs) : on efface large, on pointille épais
		var width = theme.tubeWalls() ? 2f * theme.strokeWidth() : theme.strokeWidth();
		var eraser = theme.tubeWalls() ? 4f * theme.strokeWidth() + 2f : theme.strokeWidth() + 1f;
		var alpha = (int) Math.round((LINE_ALPHA + (BLINK_LINE_ALPHA - LINE_ALPHA) * blink) * closedPart);
		if (drawFirst) {
			drawDashedFace(g2d, horizontalPassage, x, y, eraser, width, alpha, theme.doorLine(), 0, false);
		}
		if (drawSecond) {
			drawDashedFace(g2d, horizontalPassage, x, y, eraser, width, alpha, theme.doorLine(), SIZE, true);
		}
		g2d.setStroke(previousStroke);
	}

	/**
	 * @param offset    0 pour la face de gauche (ou du haut), {@code SIZE} pour celle de droite (ou du bas)
	 * @param eraseWall vrai pour effacer d'abord le trait plein du mur ; faux pour garder le bleu du mur
	 *                  sous le pointillé (la face côté couloir ouvert : le contour du labyrinthe continue)
	 */
	private static void drawDashedFace(Graphics2D g2d, boolean horizontalPassage, int x, int y, float eraser,
	        float width, int alpha, Color door, int offset, boolean eraseWall) {
		var from = FACE_END_INSET;
		var to = SIZE - FACE_END_INSET;
		if (eraseWall) {
			g2d.setStroke(new BasicStroke(eraser));
			g2d.setColor(Color.BLACK);
			drawFace(g2d, horizontalPassage, x, y, offset, from, to);
		}
		g2d.setStroke(new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, DASH, 0f));
		g2d.setColor(withAlpha(door, alpha));
		drawFace(g2d, horizontalPassage, x, y, offset, from, to);
	}

	private static void drawFace(Graphics2D g2d, boolean horizontalPassage, int x, int y, int offset, int from,
	        int to) {
		if (horizontalPassage) {
			g2d.drawLine(x + offset, y + from, x + offset, y + to);
		} else {
			g2d.drawLine(x + from, y + offset, x + to, y + offset);
		}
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
