package com.kycox.game.engine.view.map.rendering;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.util.List;
import java.util.function.Predicate;

import com.kycox.game.engine.view.map.MazeOutline;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.launcher.GuiComponent;

import static com.kycox.game.engine.view.map.rendering.WallStroke.*;

/**
 * Rendu « traits fins » du labyrinthe : un contour de 2 pixels, des coins
 * arrondis et des murs prolongés jusqu'à leurs voisins.
 *
 * <p>Étape 7D (autotiling) : les trente-deux conditions qui vivaient dans la
 * méthode de dessin sont devenues une <b>table de règles</b>. Chaque règle
 * associe une condition sur la configuration de la case ({@link WallSpot}) à un
 * trait ({@link WallStroke}). Toutes les règles sont examinées dans l'ordre de
 * la table : l'ordre est conservé de l'ancien code, car un trait dessiné deux
 * fois n'a pas la même teinte qu'un trait dessiné une fois.</p>
 */
@GuiComponent
public class LinesRendering implements Rendering {
	private final MazeTheme theme;

	public LinesRendering(MazeTheme theme) {
		this.theme = theme;
	}
	/** Une règle : si la condition est vraie pour la case, on dessine le trait. */
	private record Rule(Predicate<WallSpot> condition, WallStroke stroke) {
	}

	private static Rule rule(Predicate<WallSpot> condition, WallStroke stroke) {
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

	@Override
	public void displayScreenBlockBorders(Graphics2D g2d, MazeOutline outline, int x, int y) {
		displayScreenBlockBorders(g2d, outline, x, y, theme.strokeWidth());
	}

	/**
	 * Comme {@link #displayScreenBlockBorders(Graphics2D, MazeOutline, int, int)}, avec une
	 * épaisseur de trait donnée : le dessin en tube repasse sur les mêmes traits avec des
	 * épaisseurs et des couleurs différentes.
	 */
	public void displayScreenBlockBorders(Graphics2D g2d, MazeOutline outline, int x, int y, int strokeWidth) {
		var spot = new WallSpot(outline, x, y);
		g2d.setStroke(new BasicStroke(strokeWidth));
		for (var rule : RULES) {
			if (rule.condition().test(spot)) {
				rule.stroke().draw(g2d, spot.x(), spot.y());
			}
		}
	}
}
