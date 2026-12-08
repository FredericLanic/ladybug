package com.kycox.game.engine.view.fps;

import java.awt.Color;
import java.awt.Graphics2D;

import com.kycox.game.snapshot.MazeSnapshot;

/**
 * Dessine le labyrinthe vu à la première personne (prototype FPS) : un plafond, un sol,
 * puis une bande verticale de mur par colonne de pixels.
 * <p>
 * Pour chaque colonne, on lance un rayon ({@link RayCaster}) dans la direction de cette
 * colonne. Plus le mur touché est loin, plus la bande est courte et sombre. La distance
 * est mesurée <b>perpendiculairement à l'écran</b> (et non le long du rayon), sinon les
 * murs droits paraîtraient bombés (effet « œil de poisson »).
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
	/** Les murs vus de face nord ou sud sont plus sombres : ça dessine les angles. */
	private static final double SIDE_LIGHT = 0.75;
	/** Distance minimale retenue, pour ne pas diviser par zéro contre un mur collé. */
	private static final double MIN_DISTANCE = 0.05;

	private FpsRenderer() {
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
	 */
	public static void render(Graphics2D g2d, MazeSnapshot maze, double cameraX, double cameraY, double heading,
	        int width, int height) {
		g2d.setColor(CEILING);
		g2d.fillRect(0, 0, width, height / 2);
		g2d.setColor(FLOOR);
		g2d.fillRect(0, height / 2, width, height - height / 2);

		var halfWidthRatio = Math.tan(FIELD_OF_VIEW / 2);
		for (var column = 0; column < width; column++) {
			// -1 au bord gauche de l'écran, +1 au bord droit
			var screenX = 2.0 * (column + 0.5) / width - 1;
			var offset = Math.atan(screenX * halfWidthRatio);
			var hit = RayCaster.cast(maze, cameraX, cameraY, heading + offset);
			if (hit.distance() <= 0) {
				continue;
			}
			var distance = Math.max(MIN_DISTANCE, hit.distance() * Math.cos(offset));
			var wallHeight = height / distance;
			var top = (int) Math.max(0, (height - wallHeight) / 2);
			var bottom = (int) Math.min(height, (height + wallHeight) / 2);
			g2d.setColor(wallColor(hit.face(), distance));
			g2d.fillRect(column, top, 1, bottom - top);
		}
	}

	/** Couleur d'un mur : assombrie avec la distance, et selon la face vue. */
	static Color wallColor(RayCaster.Face face, double distance) {
		var light = Math.max(MIN_LIGHT, 1 - distance / MAX_DEPTH);
		if (face == RayCaster.Face.NORTH || face == RayCaster.Face.SOUTH) {
			light *= SIDE_LIGHT;
		}
		return new Color((int) (WALL.getRed() * light), (int) (WALL.getGreen() * light),
		        (int) (WALL.getBlue() * light));
	}
}
