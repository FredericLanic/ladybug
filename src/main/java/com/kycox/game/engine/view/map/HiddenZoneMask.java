package com.kycox.game.engine.view.map;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Utils;

/**
 * Le mode debug des zones cachées (« chemins cachés ») : le contour rouge de chaque case
 * cachée, visible ou non. Les zones se cachent ailleurs : elles sont dessinées comme des
 * murs pleins ({@link MazeSnapshot#disguised()}) et révélées autour d'un personnage qui y est
 * ({@code ScreenBlockView#displayRevealed}).
 */
public final class HiddenZoneMask {
	/** Épaisseur du contour rouge du mode debug, en pixels. */
	static final int DEBUG_OUTLINE = 1;

	/** Mode debug : le contour rouge (1 px, dans la case) de chaque case cachée, visible ou non. */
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
