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
package com.kycox.game.engine.view.map;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.view.images.FruitImages;
import com.kycox.game.engine.view.images.FruitSway;
import com.kycox.game.engine.view.images.GameImages;
import com.kycox.game.engine.view.images.LevelImages492;
import com.kycox.game.engine.view.images.PointSprites;
import com.kycox.game.engine.view.map.rendering.DisplayRendering;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

import org.springframework.beans.factory.annotation.Autowired;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

@GuiComponent
public class ScreenBlockView {

	private final FruitImages fruitImages;
	/** Absent dans les tests qui créent la vue à la main : les points restent alors plats. */
	@Autowired(required = false)
	private GameProperties gameProperties;

	private final DisplayRendering displayRendering;
	private final MazeTheme theme;
	private final MazeWallsImage mazeWallsImage;

	/** Marge autour de la case : les traits des murs débordent d'un ou deux pixels. */
	/** Pixels de plus au rayon dessiné d'un cercle de vision de zone cachée (voir {@link #displayRevealed}). */
	static final int EDGE_MARGIN = 6;
	/** Ouverture à partir de laquelle une porte laisse passer : ce n'est plus un mur. */
	private static final double PASSABLE_FROM = 0.5;
	private static final int MARGIN = 2;
	/** Luminosité d'un pixel noir une fois doré (évite un or trop sombre). */
	private static final double GOLD_FLOOR = 0.35;
	/** Part de la luminosité d'origine reportée sur l'or (garde la texture). */
	private static final double GOLD_CONTRAST = 0.9;
	/** Masques de teinte des portes (rendu en tuiles), gardés tant que le labyrinthe et le style ne changent pas. */
	private final Map<Position, BufferedImage> doorMasks = new HashMap<>();
	private int doorMasksLayoutVersion = -1;
	private LevelRendering doorMasksRendering;
	/**
	 * Cases dorées déjà calculées (D25), par position. Valables pour une forme de
	 * labyrinthe et un style de dessin : recalculées quand l'un des deux change.
	 */
	private final Map<Position, BufferedImage> goldenCells = new HashMap<>();
	private int goldenLayoutVersion = -1;
	private LevelRendering goldenRendering;
	/** Image dorée de tout le labyrinthe (murs en tube) et ce pour quoi elle a été calculée. */
	private BufferedImage goldenWholeMaze;
	private int goldenWholeLayoutVersion = -1;
	private LevelRendering goldenWholeRendering;

	public ScreenBlockView(FruitImages fruitImages, DisplayRendering displayRendering, MazeTheme theme,
	        MazeWallsImage mazeWallsImage) {
		this.fruitImages = fruitImages;
		this.mazeWallsImage = mazeWallsImage;
		this.theme = theme;
		this.displayRendering = displayRendering;
	}

	/**
	 * Dessine une case du labyrinthe.
	 *
	 * @param goldenWalls vrai pendant les phases allumées de l'effet « vie gagnée »
	 *                    (D25) : les murs sont teintés d'or, quel que soit le style
	 *                    (traits ou images) ; les couloirs restent noirs.
	 */
	public void display(Graphics2D g2d, MazeSnapshot maze, LevelRendering levelRendering, int x, int y,
	        boolean goldenWalls) {
		// une seule lecture de la case ; hors du labyrinthe (cellAt renvoie null),
		// rien à dessiner : ni murs ni décorations (alerte SonarQube Cloud)
		var cell = maze.cellAt(Utils.convertGraphicPointToBlockPoint(new Position(x, y)));
		if (cell == null) {
			return;
		}
		// les zones cachées se dessinent comme des murs pleins (chemins cachés)
		var wallsMaze = maze.disguised();
		if (goldenWalls) {
			displayGoldenWalls(g2d, wallsMaze, levelRendering, x, y);
		} else {
			g2d.setColor(theme.wall());
			displayRendering.display(g2d, wallsMaze, levelRendering, x, y);
		}
		var block = Utils.convertGraphicPointToBlockPoint(new Position(x, y));
		if (!maze.hiddenCells().contains(block)) {
			displayDecorations(g2d, cell, x, y);
		}
		maze.doors().stream().filter(d -> d.cell().equals(block)).findFirst()
		        .ifPresent(door -> DoorPainter.draw(g2d, maze, door, x, y, theme, levelRendering,
		                System.currentTimeMillis(), java.util.Set.of(), doorTintMask(maze, levelRendering, door.cell())));
	}

	/**
	 * Dessine tout le labyrinthe d'un coup (7E-2) : l'image des murs, gardée d'un
	 * battement à l'autre, puis les décorations (téléporteurs, gommes, fruits) de
	 * chaque case. À utiliser quand tout est visible et sans effet doré ; sinon,
	 * la vue passe par {@link #display} case par case.
	 */
	public void displayWholeMaze(Graphics2D g2d, MazeSnapshot maze, LevelRendering levelRendering) {
		g2d.drawImage(mazeWallsImage.baseOf(maze, levelRendering), -MazeWallsImage.MARGIN, -MazeWallsImage.MARGIN, null);
		displayAllDecorations(g2d, maze, levelRendering);
	}

	/** Vrai si les murs de ce style sont dessinés en tube : ils se dorent alors d'un seul bloc. */
	public boolean usesTubeWalls(LevelRendering levelRendering) {
		return theme.tubeWalls() && levelRendering == LevelRendering.LINES_RENDERING;
	}

	/**
	 * Comme {@link #displayWholeMaze}, avec les murs teintés d'or (effet « vie gagnée »).
	 * L'image dorée est calculée une seule fois à partir de l'image des murs, puis gardée
	 * tant que le labyrinthe et le style ne changent pas : le tube se dore d'un bloc,
	 * ses couches ne se recouvrent pas case par case.
	 */
	public void displayWholeMazeGolden(Graphics2D g2d, MazeSnapshot maze, LevelRendering levelRendering) {
		if (goldenWholeMaze == null || maze.layoutVersion() != goldenWholeLayoutVersion
		        || levelRendering != goldenWholeRendering) {
			goldenWholeMaze = toGold(mazeWallsImage.baseOf(maze, levelRendering));
			goldenWholeLayoutVersion = maze.layoutVersion();
			goldenWholeRendering = levelRendering;
		}
		g2d.drawImage(goldenWholeMaze, -MazeWallsImage.MARGIN, -MazeWallsImage.MARGIN, null);
		displayAllDecorations(g2d, maze, levelRendering);
	}

	private BufferedImage toGold(BufferedImage walls) {
		var golden = new BufferedImage(walls.getWidth(), walls.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (var py = 0; py < walls.getHeight(); py++) {
			for (var px = 0; px < walls.getWidth(); px++) {
				golden.setRGB(px, py, toGold(walls.getRGB(px, py), theme.newLifeGold()));
			}
		}
		return golden;
	}

	private void displayAllDecorations(Graphics2D g2d, MazeSnapshot maze, LevelRendering levelRendering) {
		if (levelRendering == LevelRendering.LINES_RENDERING) {
			// le dessin des traits laissait son épaisseur sur le Graphics2D, ce qui change
			// légèrement le bord des ronds dessinés ensuite : on garde ce comportement
			g2d.setStroke(new BasicStroke(theme.strokeWidth()));
		}
		for (var block = 0; block < maze.cells().size(); block++) {
			var x = block % maze.nbrBlocksByLine() * GameMainConstants.BLOCK_SIZE;
			var y = block / maze.nbrBlocksByLine() * GameMainConstants.BLOCK_SIZE;
			if (!maze.hiddenCells().contains(new Position(x / GameMainConstants.BLOCK_SIZE, y / GameMainConstants.BLOCK_SIZE))) {
				displayDecorations(g2d, maze.cells().get(block), x, y);
			}
		}
		for (var door : maze.doors()) {
			DoorPainter.draw(g2d, maze, door, door.cell().x() * GameMainConstants.BLOCK_SIZE,
			        door.cell().y() * GameMainConstants.BLOCK_SIZE, theme, levelRendering, System.currentTimeMillis(),
			        java.util.Set.of(), doorTintMask(maze, levelRendering, door.cell()));
		}
	}

	/**
	 * Révèle le labyrinthe réel dans un cercle autour de chaque personnage qui est dans une zone
	 * cachée, par-dessus le labyrinthe déguisé : sol noir, murs réels, puis décorations et portes
	 * réelles. Le cercle suit le personnage pixel par pixel et ne montre que la zone cachée et ses
	 * murs voisins. À dessiner avant le voile du mode lampe.
	 *
	 * @param revealed les cases cachées dont le centre est dans un cercle (leurs gommes se voient)
	 * @param centres  les centres, en pixels, des personnages qui sont dans une zone cachée
	 * @param radius   rayon des cercles, en pixels ; ils sont dessinés un peu plus grands
	 *                 ({@link #EDGE_MARGIN}), pour qu'un trait du labyrinthe déguisé, posé juste au bord
	 *                 d'un cercle, ne reste pas à moitié visible
	 */
	public void displayRevealed(Graphics2D g2d, MazeSnapshot maze, LevelRendering levelRendering,
	        java.util.Set<Position> revealed, java.util.List<Position> centres, double radius) {
		var size = GameMainConstants.BLOCK_SIZE;
		// la zone cachée et les cases qui la touchent, y compris en diagonale : ses murs
		var touched = new java.util.LinkedHashSet<Position>();
		for (var cell : maze.hiddenCells()) {
			for (var dy = -1; dy <= 1; dy++) {
				for (var dx = -1; dx <= 1; dx++) {
					var around = new Position(cell.x() + dx, cell.y() + dy);
					if (maze.cellAt(around) != null) {
						touched.add(around);
					}
				}
			}
		}
		var openDoors = maze.doors().stream().filter(door -> door.openness() >= PASSABLE_FROM)
		        .map(DoorSnapshot::cell).filter(touched::contains).toList();
		if (centres.isEmpty() && openDoors.isEmpty()) {
			return;
		}
		var region = new java.awt.geom.Area();
		touched.forEach(c -> region.add(new java.awt.geom.Area(new java.awt.Rectangle(c.x() * size, c.y() * size, size, size))));
		var circles = new java.awt.geom.Area();
		var drawnRadius = radius + EDGE_MARGIN;
		centres.forEach(c -> circles.add(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Double(c.x() - drawnRadius,
		        c.y() - drawnRadius, 2 * drawnRadius, 2 * drawnRadius))));
		region.intersect(circles);
		// une porte ouverte se voit toujours telle qu'elle est : un couloir qui s'enfonce dans le noir.
		// Le labyrinthe déguisé la tient pour un mur : son contour est posé sur les bords de la case.
		openDoors.forEach(cell -> region.add(new java.awt.geom.Area(new java.awt.Rectangle(cell.x() * size - EDGE_MARGIN,
		        cell.y() * size - EDGE_MARGIN, size + 2 * EDGE_MARGIN, size + 2 * EDGE_MARGIN))));
		var previousClip = g2d.getClip();
		g2d.setClip(region);
		g2d.setColor(Color.BLACK);
		g2d.fill(region);
		g2d.drawImage(mazeWallsImage.of(maze, levelRendering), -MazeWallsImage.MARGIN, -MazeWallsImage.MARGIN, null);
		var strokeBefore = g2d.getStroke();
		if (levelRendering == LevelRendering.LINES_RENDERING) {
			g2d.setStroke(new BasicStroke(theme.strokeWidth()));
		}
		for (var cell : touched) {
			if (!maze.hiddenCells().contains(cell) || revealed.contains(cell)) {
				displayDecorations(g2d, maze.cellAt(cell), cell.x() * size, cell.y() * size);
			}
		}
		for (var door : maze.doors()) {
			if (touched.contains(door.cell())) {
				DoorPainter.draw(g2d, maze, door, door.cell().x() * size, door.cell().y() * size, theme,
				        levelRendering, System.currentTimeMillis(), revealed,
				        doorTintMask(maze, levelRendering, door.cell()));
			}
		}
		g2d.setStroke(strokeBefore);
		g2d.setClip(previousClip);
	}

	/**
	 * Le masque de teinte de la tuile d'une porte : la teinte ne se pose que sur le dessin de la tuile,
	 * pas sur son noir. Aucun en rendu en traits.
	 */
	private BufferedImage doorTintMask(MazeSnapshot maze, LevelRendering levelRendering, Position cell) {
		if (levelRendering == LevelRendering.LINES_RENDERING) {
			return null;
		}
		if (maze.layoutVersion() != doorMasksLayoutVersion || levelRendering != doorMasksRendering) {
			doorMasks.clear();
			doorMasksLayoutVersion = maze.layoutVersion();
			doorMasksRendering = levelRendering;
		}
		return doorMasks.computeIfAbsent(cell, c -> {
			var size = GameMainConstants.BLOCK_SIZE;
			var tile = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			var g = tile.createGraphics();
			g.translate(-c.x() * size, -c.y() * size);
			g.setColor(theme.wall());
			displayRendering.display(g, maze.disguised(), levelRendering, c.x() * size, c.y() * size);
			g.dispose();
			return DoorPainter.tintMask(tile, theme.door());
		});
	}

	private void displayDecorations(Graphics2D g2d, CellSnapshot cell, int x, int y) {
		displayTeleportation(g2d, cell, x, y);
		displayPoints(g2d, cell, x, y);
		displayFruit(g2d, cell, x, y);
	}

	/**
	 * Dessine la version dorée des murs de la case. Elle est calculée une seule
	 * fois par case, puis gardée tant que le labyrinthe et le style ne changent
	 * pas.
	 */
	private void displayGoldenWalls(Graphics2D g2d, MazeSnapshot maze, LevelRendering levelRendering, int x, int y) {
		if (maze.layoutVersion() != goldenLayoutVersion || levelRendering != goldenRendering) {
			goldenCells.clear();
			goldenLayoutVersion = maze.layoutVersion();
			goldenRendering = levelRendering;
		}
		var golden = goldenCells.computeIfAbsent(Utils.convertGraphicPointToBlockPoint(new Position(x, y)),
		        block -> goldenCell(maze, levelRendering, x, y));
		g2d.drawImage(golden, x - MARGIN, y - MARGIN, null);
	}

	/**
	 * Dessine les murs de la case dans une image transparente, puis passe chaque
	 * pixel dessiné à l'or en gardant sa luminosité : une pierre reste une pierre,
	 * mais dorée. Les couloirs, où rien n'est dessiné, restent transparents.
	 */
	private BufferedImage goldenCell(MazeSnapshot maze, LevelRendering levelRendering, int x, int y) {
		var image = new BufferedImage(GameMainConstants.BLOCK_SIZE + 2 * MARGIN,
		        GameMainConstants.BLOCK_SIZE + 2 * MARGIN, BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		g.translate(MARGIN - x, MARGIN - y);
		g.setColor(theme.wall());
		displayRendering.display(g, maze, levelRendering, x, y);
		g.dispose();
		for (var py = 0; py < image.getHeight(); py++) {
			for (var px = 0; px < image.getWidth(); px++) {
				image.setRGB(px, py, toGold(image.getRGB(px, py), theme.newLifeGold()));
			}
		}
		return image;
	}

	/** Un pixel ARGB passé à l'or du thème : même transparence, même luminosité relative. */
	static int toGold(int argb, Color gold) {
		var alpha = argb >>> 24;
		if (alpha == 0) {
			return argb;
		}
		var red = (argb >> 16) & 0xFF;
		var green = (argb >> 8) & 0xFF;
		var blue = argb & 0xFF;
		var luminance = (0.299 * red + 0.587 * green + 0.114 * blue) / 255;
		var factor = GOLD_FLOOR + GOLD_CONTRAST * luminance;
		return alpha << 24 | channel(gold.getRed(), factor) << 16 | channel(gold.getGreen(), factor) << 8
		        | channel(gold.getBlue(), factor);
	}

	private static int channel(int goldValue, double factor) {
		return (int) Math.min(255, Math.round(goldValue * factor));
	}

	private void displayPoints(Graphics2D g2d, CellSnapshot screenBlock, int x, int y) {
		var volume = gameProperties != null && gameProperties.hasSpritesVolume();
		// affichage du point de survie des fantômes
		if (screenBlock.ghostReviver()) {
			if (volume) {
				drawCentered(g2d, PointSprites.reviver(theme.ghostReviver()), x, y);
			} else {
				g2d.setColor(theme.ghostReviver());
				g2d.fillOval(x + GameMainConstants.BLOCK_SIZE / 2 - 7, y + GameMainConstants.BLOCK_SIZE / 2 - 7 , 14, 14);
			}
		}

		// affichage du mégapoint
		if (screenBlock.point() && screenBlock.megaPoint()) {
			drawCentered(g2d, volume ? PointSprites.megaGum(System.currentTimeMillis()) : LevelImages492.MEGA_GOLD.getImage(), x, y);
		} else if (screenBlock.point()) {
			drawCentered(g2d, volume ? PointSprites.gum() : LevelImages492.GOLD.getImage(), x, y);
		}
	}

	/** Dessine l'image au centre de la case. */
	private void drawCentered(Graphics2D g2d, Image image, int x, int y) {
		g2d.drawImage(image, x + (GameMainConstants.BLOCK_SIZE - image.getWidth(null)) / 2,
		        y + (GameMainConstants.BLOCK_SIZE - image.getHeight(null)) / 2, null);
	}

	private void displayTeleportation(Graphics2D g2d, CellSnapshot screenBlock, int x, int y) {
		if (screenBlock.teleportation()) {
			g2d.setColor(theme.teleportation());
			g2d.fillOval(x + GameMainConstants.BLOCK_SIZE / 2 - 4, y + GameMainConstants.BLOCK_SIZE / 2 - 4, 10, 10);
			g2d.drawImage(GameImages.TELEPORTATION.getImage(), x, y, null);
		}
	}

	private void displayFruit(Graphics2D g2d, CellSnapshot screenBlock, int x, int y) {
		if (screenBlock.idRefFruit() != GameMainConstants.NOFRUITID) {
			FruitSway.draw(g2d, fruitImages.imageOf(screenBlock.idRefFruit()), x, y, fruitImages.isSwaying());
		}
	}
}
