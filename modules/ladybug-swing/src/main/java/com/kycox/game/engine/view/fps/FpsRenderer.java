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
import java.util.Comparator;
import java.util.List;

import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.presentation.RayCaster;

/**
 * Dessine le labyrinthe vu à la première personne (prototype FPS) : un plafond, un sol,
 * une bande verticale de mur par colonne de pixels, puis les objets (gommes, fantômes).
 * <p>
 * Pour chaque colonne, on lance un rayon ({@link RayCaster}) dans la direction de cette
 * colonne. Plus le mur touché est loin, plus la bande est courte et sombre. La distance
 * est mesurée <b>perpendiculairement à l'écran</b> (et non le long du rayon), sinon les
 * murs droits paraîtraient bombés (effet « œil de poisson »).
 * <p>
 * On garde la distance du mur de chaque colonne : un objet n'est dessiné que dans les colonnes
 * où il est plus proche que le mur, ce qui le cache (en entier ou en partie) quand il est derrière
 * un mur. On y arrive en découpant la zone de dessin, colonne par colonne visible.
 * <p>
 * Les coordonnées de la caméra sont en cases ; le cap est en radians (0 = vers l'est,
 * π/2 = vers le sud), comme dans {@link RayCaster}.
 */
public final class FpsRenderer {
	/**
	 * Champ de vision horizontal : 90 degrés. Plus large que les 66 degrés des jeux de couloirs
	 * classiques (essai du 08/12/2026) : les ouvertures sur les côtés d'un couloir apparaissent
	 * plus tôt, ce qui aide à anticiper les virages.
	 */
	static final double FIELD_OF_VIEW = Math.toRadians(90);
	/** Au-delà de cette distance (en cases), un mur est dessiné au plus sombre. */
	static final double MAX_DEPTH = 8;
	static final Color CEILING = new Color(20, 20, 45);
	static final Color FLOOR = new Color(45, 32, 22);
	static final Color WALL = new Color(70, 100, 240);
	/** Luminosité minimale d'un mur lointain (0 = noir, 1 = pleine lumière). */
	private static final double MIN_LIGHT = 0.15;
	/** Luminosité minimale d'un objet lointain : plus claire que les murs, pour qu'on le repère. */
	private static final double MIN_SPRITE_LIGHT = 0.4;
	/** Les murs vus de face nord ou sud sont plus sombres : ça dessine les angles. */
	private static final double SIDE_LIGHT = 0.75;
	/** Distance minimale retenue, pour ne pas diviser par zéro contre un mur collé. */
	private static final double MIN_DISTANCE = 0.05;
	/** Un objet plus près que cela (en cases) est derrière l'œil ou collé à lui : on ne le dessine pas. */
	private static final double MIN_SPRITE_DISTANCE = 0.15;

	/** La forme d'un objet. */
	public enum Kind {
		/** Un disque : une gomme. */
		DISC,
		/** Un fantôme vu de face. */
		GHOST,
		/** Un fantôme effrayé (par une méga-gomme). */
		SCARED_GHOST
	}

	/**
	 * Un objet vu de face (une gomme, un fantôme).
	 *
	 * @param x      abscisse du centre, en cases
	 * @param y      ordonnée du centre, en cases
	 * @param radius demi-largeur, en cases (1 = la hauteur d'un mur)
	 * @param lift   hauteur du centre sous le niveau des yeux, en hauteurs de mur : 0 au niveau des
	 *               yeux, 0,5 posé sur le sol
	 * @param color  couleur en pleine lumière
	 * @param kind   forme
	 */
	public record Sprite(double x, double y, double radius, double lift, Color color, Kind kind) {
		/** Un disque. */
		public Sprite(double x, double y, double radius, double lift, Color color) {
			this(x, y, radius, lift, color, Kind.DISC);
		}
	}

	/**
	 * Tout ce qu'il faut savoir de la caméra et de l'écran pour placer un objet. Une classe et non un
	 * {@code record} : elle contient un tableau, et personne ne compare deux {@code View}.
	 */
	private static final class View {
		private final double cameraX;
		private final double cameraY;
		private final double cos;
		private final double sin;
		private final int width;
		private final int height;
		private final double halfWidthRatio;
		/** Distance du mur dans chaque colonne de l'écran. */
		private final double[] wallDistances;

		View(double cameraX, double cameraY, double cos, double sin, int width, int height, double halfWidthRatio,
		        double[] wallDistances) {
			this.cameraX = cameraX;
			this.cameraY = cameraY;
			this.cos = cos;
			this.sin = sin;
			this.width = width;
			this.height = height;
			this.halfWidthRatio = halfWidthRatio;
			this.wallDistances = wallDistances;
		}

		/** Distance de l'objet devant la caméra (négative s'il est derrière). */
		double depthOf(Sprite sprite) {
			return (sprite.x() - cameraX) * cos + (sprite.y() - cameraY) * sin;
		}
	}

	private FpsRenderer() {
	}

	/** Comme {@link #render(Graphics2D, MazeSnapshot, double, double, double, int, int, List)}, sans objet. */
	public static void render(Graphics2D g2d, MazeSnapshot maze, double cameraX, double cameraY, double heading,
	        int width, int height) {
		render(g2d, maze, cameraX, cameraY, heading, width, height, List.of());
	}

	/**
	 * Dessine la vue sur toute la zone donnée.
	 *
	 * @param g2d     où dessiner
	 * @param maze    labyrinthe
	 * @param cameraX abscisse de la caméra, en cases
	 * @param cameraY ordonnée de la caméra, en cases
	 * @param heading cap de la caméra, en radians
	 * @param width   largeur de la zone, en pixels
	 * @param height  hauteur de la zone, en pixels
	 * @param sprites les objets à dessiner (gommes, fantômes), dans n'importe quel ordre
	 */
	public static void render(Graphics2D g2d, MazeSnapshot maze, double cameraX, double cameraY, double heading,
	        int width, int height, List<Sprite> sprites) {
		g2d.setColor(CEILING);
		g2d.fillRect(0, 0, width, height / 2);
		g2d.setColor(FLOOR);
		g2d.fillRect(0, height / 2, width, height - height / 2);

		var halfWidthRatio = StrictMath.tan(FIELD_OF_VIEW / 2);
		var wallDistances = new double[width];
		for (var column = 0; column < width; column++) {
			// -1 au bord gauche de l'écran, +1 au bord droit
			var screenX = 2.0 * (column + 0.5) / width - 1;
			var offset = StrictMath.atan(screenX * halfWidthRatio);
			var hit = RayCaster.cast(maze, cameraX, cameraY, heading + offset);
			if (hit.distance() <= 0) {
				continue;
			}
			var distance = Math.max(MIN_DISTANCE, hit.distance() * StrictMath.cos(offset));
			wallDistances[column] = distance;
			var wallHeight = height / distance;
			var top = (int) Math.max(0, (height - wallHeight) / 2);
			var bottom = (int) Math.min(height, (height + wallHeight) / 2);
			g2d.setColor(wallColor(hit.face(), distance));
			g2d.fillRect(column, top, 1, bottom - top);
		}
		var view = new View(cameraX, cameraY, StrictMath.cos(heading), StrictMath.sin(heading), width, height, halfWidthRatio,
		        wallDistances);
		// du plus loin au plus proche, pour que les proches recouvrent les lointains
		sprites.stream().sorted(Comparator.comparingDouble(view::depthOf).reversed())
		        .forEach(sprite -> drawSprite(g2d, sprite, view));
	}

	/** Place un objet à l'écran et le dessine dans les seules colonnes où aucun mur ne le cache. */
	private static void drawSprite(Graphics2D g2d, Sprite sprite, View view) {
		var depth = view.depthOf(sprite);
		if (depth < MIN_SPRITE_DISTANCE || depth > MAX_DEPTH) {
			return;
		}
		var dx = sprite.x() - view.cameraX;
		var dy = sprite.y() - view.cameraY;
		// décalage vers la droite de l'écran
		var lateral = -dx * view.sin + dy * view.cos;
		var pixelsPerCell = view.height / depth;
		var radius = sprite.radius() * pixelsPerCell;
		var centerX = (lateral / depth / view.halfWidthRatio + 1) / 2 * view.width;
		var centerY = view.height / 2.0 + sprite.lift() * pixelsPerCell;
		var first = Math.max(0, (int) Math.floor(centerX - radius));
		var last = Math.min(view.width - 1, (int) Math.ceil(centerX + radius));
		var light = spriteLight(depth);
		var previousClip = g2d.getClip();
		var column = first;
		while (column <= last) {
			if (depth >= view.wallDistances[column]) {
				column++;
				continue;
			}
			// une suite de colonnes où l'objet est devant le mur : on la découpe et on dessine l'objet entier
			var runStart = column;
			while (column <= last && depth < view.wallDistances[column]) {
				column++;
			}
			g2d.clipRect(runStart, 0, column - runStart, view.height);
			paint(g2d, sprite, centerX, centerY, radius, light);
			g2d.setClip(previousClip);
		}
	}

	private static void paint(Graphics2D g2d, Sprite sprite, double centerX, double centerY, double radius,
	        double light) {
		var g = (Graphics2D) g2d.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		var color = shade(sprite.color(), light);
		switch (sprite.kind()) {
			case DISC -> {
				g.setColor(color);
				g.fill(new Ellipse2D.Double(centerX - radius, centerY - radius, 2 * radius, 2 * radius));
			}
			case GHOST -> GhostSilhouette.draw(g, centerX, centerY, radius, color, false, light);
			case SCARED_GHOST -> GhostSilhouette.draw(g, centerX, centerY, radius, color, true, light);
		}
		g.dispose();
	}

	/** Couleur d'un mur : assombrie avec la distance, et selon la face vue. */
	static Color wallColor(RayCaster.Face face, double distance) {
		var light = Math.max(MIN_LIGHT, 1 - distance / MAX_DEPTH);
		if (face == RayCaster.Face.NORTH || face == RayCaster.Face.SOUTH) {
			light *= SIDE_LIGHT;
		}
		return shade(WALL, light);
	}

	/** Couleur d'un objet : assombrie avec la distance, mais moins que les murs. */
	static Color spriteColor(Color color, double distance) {
		return shade(color, spriteLight(distance));
	}

	private static double spriteLight(double distance) {
		return Math.max(MIN_SPRITE_LIGHT, 1 - distance / MAX_DEPTH);
	}

	/** La couleur à une luminosité donnée (1 = inchangée, 0 = noire). */
	static Color shade(Color color, double light) {
		return new Color((int) (color.getRed() * light), (int) (color.getGreen() * light),
		        (int) (color.getBlue() * light));
	}
}
