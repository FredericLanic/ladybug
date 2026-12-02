package com.kycox.game.engine.view.map.rendering;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.view.map.MazeOutline;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.launcher.GuiComponent;

import java.awt.Graphics2D;
import java.util.EnumMap;

/**
 * Choisit, selon le style du niveau, la façon de dessiner les murs d'une case
 * ({@link Rendering}), puis lui confie le dessin.
 */
@GuiComponent
public class DisplayRendering {

	private final EnumMap<LevelRendering, Rendering> renderings = new EnumMap<>(LevelRendering.class);

	private final MazeOutline mazeOutline;
	private final LinesRendering linesRendering;

	public DisplayRendering(MazeOutline mazeOutline, LinesRendering linesRendering, TilesRendering492 tilesRendering492, TilesRendering584 tilesRendering584, TilesRenderingRedLines tilesRenderingRedLines) {
		this.mazeOutline = mazeOutline;
		this.linesRendering = linesRendering;
		renderings.put(LevelRendering.LINES_RENDERING, linesRendering);
		renderings.put(LevelRendering.TILES_RENDERING_492, tilesRendering492);
		renderings.put(LevelRendering.TILES_RENDERING_584, tilesRendering584);
		renderings.put(LevelRendering.TILES_RENDERING_REDLINES, tilesRenderingRedLines);
	}

	/**
	 * Dessine les murs d'une case dans le style du niveau.
	 *
	 * @param maze           labyrinthe à dessiner
	 * @param levelRendering style de dessin des murs
	 * @param x              abscisse du coin haut-gauche de la case, en pixels
	 * @param y              ordonnée du coin haut-gauche de la case, en pixels
	 */
	public void display(Graphics2D g2d, MazeSnapshot maze, LevelRendering levelRendering, int x, int y) {
		renderings.get(levelRendering).displayScreenBlockBorders(g2d, mazeOutline.of(maze), x, y);
	}

	/**
	 * Dessine les murs d'une case en traits fins, avec une épaisseur donnée : une
	 * couche du dessin en tube ({@link com.kycox.game.engine.view.map.MazeTheme#tubeLayers()}).
	 */
	public void displayLinesLayer(Graphics2D g2d, MazeSnapshot maze, int x, int y, int strokeWidth) {
		linesRendering.displayScreenBlockBorders(g2d, mazeOutline.of(maze), x, y, strokeWidth);
	}

}
