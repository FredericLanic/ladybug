package com.kycox.game.engine.view.map;

import java.awt.Graphics2D;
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
	public static final int MARGIN = 5;

	private final DisplayRendering displayRendering;
	private final MazeTheme theme;

	/** Une image gardée, avec la forme du labyrinthe et le style pour lesquels elle a été calculée. */
	private static final class Slot {
		private BufferedImage image;
		private int layoutVersion = -1;
		private LevelRendering rendering;
	}

	/** Les murs réels, et les murs « déguisés » (zones cachées comptées comme des murs) : deux images, jamais recalculées l'une pour l'autre. */
	private final Slot real = new Slot();
	private final Slot disguised = new Slot();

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
		return keep(real, maze, levelRendering);
	}

	/**
	 * L'image de base à dessiner : celle des murs déguisés quand le niveau a des zones
	 * cachées (elles disparaissent dans les murs), sinon celle des murs réels.
	 */
	public BufferedImage baseOf(MazeSnapshot maze, LevelRendering levelRendering) {
		if (maze.hiddenCells().isEmpty()) {
			return of(maze, levelRendering);
		}
		return keep(disguised, maze.disguised(), levelRendering);
	}

	private BufferedImage keep(Slot slot, MazeSnapshot maze, LevelRendering levelRendering) {
		if (slot.image == null || maze.layoutVersion() != slot.layoutVersion || levelRendering != slot.rendering) {
			slot.image = draw(maze, levelRendering);
			slot.layoutVersion = maze.layoutVersion();
			slot.rendering = levelRendering;
		}
		return slot.image;
	}

	private BufferedImage draw(MazeSnapshot maze, LevelRendering levelRendering) {
		var size = GameMainConstants.BLOCK_SIZE;
		var result = new BufferedImage(maze.nbrBlocksByLine() * size + 2 * MARGIN, maze.nbrLines() * size + 2 * MARGIN,
		        BufferedImage.TYPE_INT_ARGB);
		var g = result.createGraphics();
		g.translate(MARGIN, MARGIN);
		if (theme.tubeWalls() && levelRendering == LevelRendering.LINES_RENDERING) {
			drawTube(g, maze);
		} else {
			g.setColor(theme.wall());
			for (var y = 0; y < maze.nbrLines() * size; y += size) {
				for (var x = 0; x < maze.nbrBlocksByLine() * size; x += size) {
					displayRendering.display(g, maze, levelRendering, x, y);
				}
			}
		}
		g.dispose();
		return result;
	}

	/**
	 * Murs en tube : une couche après l'autre sur <b>tout</b> le labyrinthe (et non case
	 * par case), pour que le bord sombre d'une case ne recouvre pas le liseré de sa voisine.
	 */
	private void drawTube(Graphics2D g, MazeSnapshot maze) {
		var size = GameMainConstants.BLOCK_SIZE;
		for (var layer : theme.tubeLayers()) {
			var layerGraphics = (Graphics2D) g.create();
			layerGraphics.translate(-layer.offset(), -layer.offset());
			layerGraphics.setColor(layer.color());
			for (var y = 0; y < maze.nbrLines() * size; y += size) {
				for (var x = 0; x < maze.nbrBlocksByLine() * size; x += size) {
					displayRendering.displayLinesLayer(layerGraphics, maze, x, y, layer.width());
				}
			}
			layerGraphics.dispose();
		}
	}
}
