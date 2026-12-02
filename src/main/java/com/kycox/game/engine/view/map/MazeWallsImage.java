package com.kycox.game.engine.view.map;

import java.awt.image.BufferedImage;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.view.map.rendering.DisplayRendering;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.snapshot.MazeSnapshot;

/**
 * Image des murs de tout le labyrinthe, dessinée une seule fois par niveau (7E-2)
 * au lieu d'être redessinée case par case à chaque battement.
 * <p>
 * L'image est gardée tant que la forme du labyrinthe et le style de dessin ne
 * changent pas. Elle est transparente là où il n'y a pas de mur, et déborde de
 * {@link #MARGIN} pixels de chaque côté, car les traits des murs dépassent un peu
 * de leur case.
 */
@GuiComponent
public class MazeWallsImage {

	/** Marge autour du labyrinthe : les traits des murs débordent d'un ou deux pixels. */
	public static final int MARGIN = 2;

	private final DisplayRendering displayRendering;
	private final MazeTheme theme;

	private BufferedImage image;
	private int layoutVersion = -1;
	private LevelRendering rendering;

	public MazeWallsImage(DisplayRendering displayRendering, MazeTheme theme) {
		this.displayRendering = displayRendering;
		this.theme = theme;
	}

	/**
	 * Renvoie l'image des murs du labyrinthe, en la redessinant seulement si le
	 * niveau ou le style a changé. Son coin haut gauche est à
	 * {@code (-MARGIN, -MARGIN)} par rapport au labyrinthe.
	 */
	public BufferedImage of(MazeSnapshot maze, LevelRendering levelRendering) {
		if (image == null || maze.layoutVersion() != layoutVersion || levelRendering != rendering) {
			image = draw(maze, levelRendering);
			layoutVersion = maze.layoutVersion();
			rendering = levelRendering;
		}
		return image;
	}

	private BufferedImage draw(MazeSnapshot maze, LevelRendering levelRendering) {
		var size = GameMainConstants.BLOCK_SIZE;
		var result = new BufferedImage(maze.nbrBlocksByLine() * size + 2 * MARGIN, maze.nbrLines() * size + 2 * MARGIN,
		        BufferedImage.TYPE_INT_ARGB);
		var g = result.createGraphics();
		g.translate(MARGIN, MARGIN);
		g.setColor(theme.wall());
		for (var y = 0; y < maze.nbrLines() * size; y += size) {
			for (var x = 0; x < maze.nbrBlocksByLine() * size; x += size) {
				displayRendering.display(g, maze, levelRendering, x, y);
			}
		}
		g.dispose();
		return result;
	}
}
