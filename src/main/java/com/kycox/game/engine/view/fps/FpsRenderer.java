package com.kycox.game.engine.view.fps;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Comparator;
import java.util.List;

import com.kycox.game.snapshot.MazeSnapshot;

/**
 * Dessine le labyrinthe vu à la première personne (prototype FPS) : un plafond, un sol,
 * une bande verticale de mur par colonne de pixels, puis les objets (gommes, fantômes).
 * <p>
 * Pour chaque colonne, on lance un rayon ({@link RayCaster}) dans la direction de cette
 * colonne. Plus le mur touché est loin, plus la bande est courte et sombre. La distance
 * est mesurée <b>perpendiculairement à l'écran</b> (et non le long du rayon), sinon les
 * murs droits paraîtraient bombés (effet « œil de poisson »).
 * <p>
 * On garde la distance du mur de chaque colonne : un objet n'est dessiné dans une colonne
 * que s'il est plus proche que le mur, ce qui le cache quand il est derrière un mur.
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

	/**
	 * Un objet vu de face, dessiné comme un disque (une gomme, un fantôme).
	 *
	 * @param x      abscisse du centre, en cases
	 * @param y      ordonnée du centre, en cases
	 * @param radius rayon, en cases (1 = la hauteur d'un mur)
	 * @param lift   hauteur du centre sous le niveau des yeux, en hauteurs de mur : 0 au niveau des
	 *               yeux, 0,5 posé sur le sol
	 * @param color  couleur en pleine lumière
	 */
	public record Sprite(double x, double y, double radius, double lift, Color color) {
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

		var halfWidthRatio = Math.tan(FIELD_OF_VIEW / 2);
		var wallDistances = new double[width];
		for (var column = 0; column < width; column++) {
			// -1 au bord gauche de l'écran, +1 au bord droit
			var screenX = 2.0 * (column + 0.5) / width - 1;
			var offset = Math.atan(screenX * halfWidthRatio);
			var hit = RayCaster.cast(maze, cameraX, cameraY, heading + offset);
			if (hit.distance() <= 0) {
				continue;
			}
			var distance = Math.max(MIN_DISTANCE, hit.distance() * Math.cos(offset));
			wallDistances[column] = distance;
			var wallHeight = height / distance;
			var top = (int) Math.max(0, (height - wallHeight) / 2);
			var bottom = (int) Math.min(height, (height + wallHeight) / 2);
			g2d.setColor(wallColor(hit.face(), distance));
			g2d.fillRect(column, top, 1, bottom - top);
		}
		drawSprites(g2d, sprites, cameraX, cameraY, heading, width, height, halfWidthRatio, wallDistances);
	}

	/** Les objets du plus loin au plus proche, pour que les proches recouvrent les lointains. */
	private static void drawSprites(Graphics2D g2d, List<Sprite> sprites, double cameraX, double cameraY,
	        double heading, int width, int height, double halfWidthRatio, double[] wallDistances) {
		var cos = Math.cos(heading);
		var sin = Math.sin(heading);
		sprites.stream().sorted(Comparator.comparingDouble((Sprite s) -> depthOf(s, cameraX, cameraY, cos, sin)).reversed())
		        .forEach(sprite -> {
			        var dx = sprite.x() - cameraX;
			        var dy = sprite.y() - cameraY;
			        // distance devant la caméra, et décalage vers la droite de l'écran
			        var depth = dx * cos + dy * sin;
			        var lateral = -dx * sin + dy * cos;
			        if (depth < MIN_SPRITE_DISTANCE || depth > MAX_DEPTH) {
				        return;
			        }
			        var screenCenter = (lateral / depth / halfWidthRatio + 1) / 2 * width;
			        var pixelsPerCell = height / depth;
			        var radius = sprite.radius() * pixelsPerCell;
			        var centerY = height / 2.0 + sprite.lift() * pixelsPerCell;
			        g2d.setColor(spriteColor(sprite.color(), depth));
			        var first = Math.max(0, (int) Math.floor(screenCenter - radius));
			        var last = Math.min(width - 1, (int) Math.ceil(screenCenter + radius));
			        for (var column = first; column <= last; column++) {
				        // caché par un mur plus proche dans cette colonne
				        if (depth >= wallDistances[column]) {
					        continue;
				        }
				        var t = (column + 0.5 - screenCenter) / radius;
				        if (Math.abs(t) > 1) {
					        continue;
				        }
				        var half = radius * Math.sqrt(1 - t * t);
				        var top = (int) Math.max(0, Math.round(centerY - half));
				        var bottom = (int) Math.min(height, Math.round(centerY + half));
				        g2d.fillRect(column, top, 1, Math.max(0, bottom - top));
			        }
		        });
	}

	private static double depthOf(Sprite sprite, double cameraX, double cameraY, double cos, double sin) {
		return (sprite.x() - cameraX) * cos + (sprite.y() - cameraY) * sin;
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
		return shade(color, Math.max(MIN_SPRITE_LIGHT, 1 - distance / MAX_DEPTH));
	}

	private static Color shade(Color color, double light) {
		return new Color((int) (color.getRed() * light), (int) (color.getGreen() * light),
		        (int) (color.getBlue() * light));
	}
}
