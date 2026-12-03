package com.kycox.game.engine.view.map;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.engine.view.VisibilityRule;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Utils;

/**
 * Le noir posé sur les zones cachées (« chemins cachés »). À dessiner <b>après</b> les
 * personnages : il cache d'un coup les gommes, les fruits et les personnages d'une zone
 * que personne n'explore. Autour d'un personnage qui est dans la zone, la case reste visible.
 */
public final class HiddenZoneMask {
	/** Épaisseur du contour rouge du mode debug, en pixels. */
	static final int DEBUG_OUTLINE = 3;

	/** Noir sur chaque case cachée de la zone que {@code visibility} ne révèle pas. */
	public void draw(Graphics2D g2d, MazeSnapshot maze, VisibilityRule visibility) {
		var hidden = maze.hiddenCells();
		if (hidden.isEmpty()) {
			return;
		}
		g2d.setColor(Color.BLACK);
		for (var cell : hidden) {
			if (!visibility.isHiddenCellRevealed(cell, hidden)) {
				var pixels = Utils.convertBlockPointToGraphicPoint(cell);
				g2d.fillRect(pixels.x(), pixels.y(), GameMainConstants.BLOCK_SIZE, GameMainConstants.BLOCK_SIZE);
			}
		}
	}

	/** Mode debug : le contour rouge (3 px, dans la case) de chaque case cachée, visible ou non. */
	public void drawDebugOutlines(Graphics2D g2d, MazeSnapshot maze) {
		var previousStroke = g2d.getStroke();
		g2d.setColor(Color.RED);
		g2d.setStroke(new BasicStroke(DEBUG_OUTLINE));
		var half = DEBUG_OUTLINE / 2.0;
		for (var cell : maze.hiddenCells()) {
			var pixels = Utils.convertBlockPointToGraphicPoint(cell);
			var side = GameMainConstants.BLOCK_SIZE - DEBUG_OUTLINE;
			g2d.draw(new java.awt.geom.Rectangle2D.Double(pixels.x() + half, pixels.y() + half, side, side));
		}
		g2d.setStroke(previousStroke);
	}
}
