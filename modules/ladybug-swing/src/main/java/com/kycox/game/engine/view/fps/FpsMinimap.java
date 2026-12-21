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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.visibility.VisibilityRule;

/**
 * Prototype FPS : le plan du labyrinthe, en petit dans le coin en haut à droite.
 * C'est la vue du dessus ordinaire, réduite, avec Ladybug (disque bleu) et les
 * fantômes (disques de leur couleur, blancs quand ils sont effrayés). Il montre
 * tout le labyrinthe, sans brouillard ; les fantômes suivent la règle de
 * visibilité (mode lampe, zones cachées).
 */
public final class FpsMinimap {
	/** Ladybug sur le plan, en bleu vif (les fantômes sont rouge, rose, orange, cyan ou blancs). */
	public static final Color LADYBUG_COLOR = new Color(30, 144, 255);
	/** Largeur du plan, en part de la largeur de l'écran, avec un plafond en pixels. */
	private static final double WIDTH_RATIO = 0.28;
	private static final double MAX_WIDTH = 320;
	/** Distance du plan au bord de l'écran, en pixels. */
	private static final int MARGIN = 12;
	/** Fond sombre, pour que le plan reste lisible sur n'importe quel mur, et son débord autour du plan. */
	private static final Color BACKGROUND = new Color(0, 0, 0, 170);
	private static final int BACKGROUND_PADDING = 4;
	/** Rayon du disque d'un personnage, en pixels du labyrinthe. */
	private static final int DISC_RADIUS = 16;
	/** La position d'un personnage est le coin haut-gauche de sa case : son centre est à une demi-case. */
	private static final double HALF_BLOCK = GameMainConstants.BLOCK_SIZE / 2.0;

	private final ScreenBlockView screenBlockView;

	public FpsMinimap(ScreenBlockView screenBlockView) {
		this.screenBlockView = screenBlockView;
	}

	void draw(Graphics2D g2d, GameSnapshot snapshot, VisibilityRule visibility, int viewWidth) {
		var mazeWidth = snapshot.maze().nbrBlocksByLine() * GameMainConstants.BLOCK_SIZE;
		var mazeHeight = snapshot.maze().nbrLines() * GameMainConstants.BLOCK_SIZE;
		var scale = Math.min(viewWidth * WIDTH_RATIO, MAX_WIDTH) / mazeWidth;
		var left = viewWidth - MARGIN - mazeWidth * scale;
		var map = (Graphics2D) g2d.create();
		map.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		map.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		drawBackground(map, left, mazeWidth * scale, mazeHeight * scale);
		map.translate(left, MARGIN);
		map.scale(scale, scale);
		screenBlockView.displayWholeMaze(map, snapshot.maze(), snapshot.levelRendering());
		drawCharacters(map, snapshot, visibility);
		map.dispose();
	}

	private static void drawBackground(Graphics2D map, double left, double width, double height) {
		map.setColor(BACKGROUND);
		map.fill(new Rectangle2D.Double(left - BACKGROUND_PADDING, MARGIN - BACKGROUND_PADDING,
		        width + 2 * BACKGROUND_PADDING, height + 2 * BACKGROUND_PADDING));
	}

	private static void drawCharacters(Graphics2D map, GameSnapshot snapshot, VisibilityRule visibility) {
		for (var ghost : FpsSprites.visibleGhosts(snapshot, visibility)) {
			drawDisc(map, ghost.position(),
			        FpsSprites.isScared(ghost) ? Color.WHITE : GhostPalette.of(ghost.color()));
		}
		// Ladybug en dernier : elle reste visible même quand un fantôme est sur la même case
		// un fantôme suivi est déjà dessiné avec les autres, à sa couleur
		snapshot.followedCharacter().filter(followed -> !followed.ghost())
		        .ifPresent(followed -> drawDisc(map, followed.position(), LADYBUG_COLOR));
	}

	/** Un disque de la taille d'un personnage, au milieu de la case dont voici le coin haut-gauche. */
	private static void drawDisc(Graphics2D map, Position corner, Color color) {
		map.setColor(color);
		map.fill(new Ellipse2D.Double(corner.x() + HALF_BLOCK - DISC_RADIUS, corner.y() + HALF_BLOCK - DISC_RADIUS,
		        2.0 * DISC_RADIUS, 2.0 * DISC_RADIUS));
	}
}
