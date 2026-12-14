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
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Donne du volume aux fantômes : corps en tube, chapeau en dôme, bandeau de pirate
 * redessiné (lanière, cache-œil, ombre portée).
 *
 * <p>L'outil part toujours des images d'origine ({@code tools/sprites-originaux/ghosts}),
 * jamais d'une image déjà retouchée : on peut le relancer sans cumuler les effets.</p>
 *
 * <pre>
 *   java tools/SpriteVolume.java tools/sprites-originaux/ghosts modules/ladybug-core/src/main/resources/images/ghosts
 * </pre>
 *
 * <p>Les yeux ne sont pas touchés (ils sont recopiés tels quels). Le bandeau est
 * dessiné <b>par-dessus</b> les yeux dans le jeu : le cache-œil recouvre donc l'œil
 * droit. Son ombre portée sur le corps est cuite dans le calque du bandeau, car elle
 * dépend de la direction du fantôme.</p>
 *
 * <p>Ladybug n'est pas concernée : le jeu la tourne à l'affichage, son éclairage est
 * posé dans le code (BallLighting).</p>
 */
public class SpriteVolume {
	private static final int SIZE = 46;
	/** Sur-échantillonnage du dessin de la lanière et du patch (anticrénelage). */
	private static final int K = 8;

	// lumière du haut à gauche, un peu vers l'avant
	private static final double LIGHT_NORM = Math.sqrt(0.5 * 0.5 + 0.6 * 0.6 + 0.62 * 0.62);
	private static final double LX = -0.5 / LIGHT_NORM;
	private static final double LY = -0.6 / LIGHT_NORM;
	private static final double LZ = 0.62 / LIGHT_NORM;

	/** Demi-largeur de la lanière, en pixels de l'image : environ 3,6 px au milieu. */
	private static final double STRAP_HALF_WIDTH = 1.8;
	/** Le patch dépasse l'œil de ce nombre de pixels (un peu plus en largeur qu'en hauteur). */
	private static final double PATCH_GROW = 1.4;
	/** 0 = patch très bombé ; plus la valeur est basse, plus il est plat. */
	private static final double PATCH_FLATNESS = 0.55;

	private static final String[] COLORS = { "red", "cyan", "orange", "pink", "grey", "camouflage", "greyCamouflage" };
	private static final String[] DIRECTIONS = { "Up", "Down", "Left", "Right" };

	public static void main(String[] args) throws IOException {
		if (args.length != 2) {
			System.err.println("Usage : java tools/SpriteVolume.java <dossier des originaux> <dossier de sortie>");
			System.exit(1);
		}
		var in = Path.of(args[0]);
		var out = Path.of(args[1]);
		var silhouette = load(in.resolve("color/red.png"));

		for (var color : COLORS) {
			save(tube(load(in.resolve("color/" + color + ".png"))), out.resolve("color/" + color + ".png"));
		}
		save(hat(load(in.resolve("hat/Hat.png")), silhouette), out.resolve("hat/Hat.png"));
		for (var direction : DIRECTIONS) {
			var eyes = load(in.resolve("eyes/" + direction + "Eyes.png"));
			var band = load(in.resolve("headband/Headband" + direction + ".png"));
			save(headband(eyes, band, silhouette), out.resolve("headband/Headband" + direction + ".png"));
		}
		System.out.println("Sprites écrits dans " + out);
	}

	// ---------- lecture / écriture ----------

	private static BufferedImage load(Path path) throws IOException {
		var image = ImageIO.read(path.toFile());
		var argb = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = argb.createGraphics();
		g2d.drawImage(image, 0, 0, null);
		g2d.dispose();
		return argb;
	}

	private static void save(BufferedImage image, Path path) throws IOException {
		Files.createDirectories(path.getParent());
		ImageIO.write(image, "png", new File(path.toString()));
	}

	private static int clamp(double value) {
		return (int) Math.max(0, Math.min(255, Math.round(value)));
	}

	private static int argb(int alpha, double r, double g, double b) {
		return (alpha << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	// ---------- corps : un tube arrondi en haut ----------

	/** Boîte englobante des pixels non transparents : {minX, minY, maxX, maxY}. */
	private static int[] bounds(BufferedImage image) {
		int minX = SIZE, minY = SIZE, maxX = -1, maxY = -1;
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				if ((image.getRGB(x, y) >>> 24) > 0) {
					minX = Math.min(minX, x);
					maxX = Math.max(maxX, x);
					minY = Math.min(minY, y);
					maxY = Math.max(maxY, y);
				}
			}
		}
		return new int[] { minX, minY, maxX, maxY };
	}

	/**
	 * Dégradé de cylindre vertical : sombre sur les bords, clair sur une bande décalée
	 * vers la gauche, et dôme sphérique en haut.
	 */
	static BufferedImage tube(BufferedImage body) {
		var out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var b = bounds(body);
		var width = b[2] - b[0] + 1;
		var centerX = (b[0] + b[2] + 1) / 2.0;
		var domeCenterY = b[1] + width / 2.0;
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				var pixel = body.getRGB(x, y);
				var alpha = pixel >>> 24;
				if (alpha == 0) {
					continue;
				}
				var nx = (x + 0.5 - centerX) / (width / 2.0);
				var ny = (y + 0.5 < domeCenterY) ? (y + 0.5 - domeCenterY) / (width / 2.0) : 0;
				var length = Math.hypot(nx, ny);
				if (length > 0.97) {
					nx = nx / length * 0.97;
					ny = ny / length * 0.97;
					length = 0.97;
				}
				var nz = Math.sqrt(1 - length * length);
				var dot = nx * LX + ny * LY + nz * LZ;
				var factor = 0.42 + 0.78 * Math.max(0, dot);
				var specular = Math.pow(Math.max(0, 2 * dot * nz - LZ), 22) * 0.6 * 255;
				out.setRGB(x, y, argb(alpha, ((pixel >> 16) & 255) * factor + specular,
				        ((pixel >> 8) & 255) * factor + specular, (pixel & 255) * factor + specular));
			}
		}
		return out;
	}

	// ---------- chapeau : un dôme, avec son ombre sur le visage ----------

	static BufferedImage hat(BufferedImage hat, BufferedImage silhouette) {
		var out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var b = bounds(hat);
		var width = b[2] - b[0] + 1;
		var height = b[3] - b[1] + 1;
		var centerX = (b[0] + b[2] + 1) / 2.0;
		var centerY = (b[1] + b[3] + 1) / 2.0;
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				var pixel = hat.getRGB(x, y);
				var alpha = pixel >>> 24;
				if (alpha == 0) {
					// ombre douce sous le bord du chapeau, seulement sur le corps
					var cast = 0.4 * alphaAt(hat, x, y - 1) + 0.2 * alphaAt(hat, x, y - 2);
					if (cast > 0 && (silhouette.getRGB(x, y) >>> 24) > 0) {
						out.setRGB(x, y, argb(clamp(cast * 255 * 0.85), 0, 0, 0));
					}
					continue;
				}
				var nx = (x + 0.5 - centerX) / (width / 2.0) * 0.8;
				var ny = (y + 0.5 - centerY) / (height / 2.0) * 0.8;
				var nz = Math.sqrt(Math.max(0.05, 1 - nx * nx - ny * ny));
				var dot = nx * LX + ny * LY + nz * LZ;
				var factor = 0.5 + 0.7 * Math.max(0, dot);
				var specular = Math.pow(Math.max(0, 2 * dot * nz - LZ), 16) * 0.3 * 255;
				out.setRGB(x, y, argb(alpha, ((pixel >> 16) & 255) * factor + specular,
				        ((pixel >> 8) & 255) * factor + specular, (pixel & 255) * factor + specular));
			}
		}
		return out;
	}

	private static double alphaAt(BufferedImage image, int x, int y) {
		if (x < 0 || y < 0 || x >= SIZE || y >= SIZE) {
			return 0;
		}
		return (image.getRGB(x, y) >>> 24) / 255.0;
	}

	// ---------- bandeau de pirate : lanière + cache-œil + ombre portée ----------

	/**
	 * Boîte de l'œil droit : le groupe de colonnes le plus à droite de l'image des yeux.
	 * Renvoie {centre x, centre y, demi-largeur, demi-hauteur}.
	 */
	private static double[] rightEye(BufferedImage eyes) {
		var column = new boolean[SIZE];
		for (var x = 0; x < SIZE; x++) {
			for (var y = 0; y < SIZE; y++) {
				if ((eyes.getRGB(x, y) >>> 24) > 40) {
					column[x] = true;
				}
			}
		}
		var right = SIZE - 1;
		while (right > 0 && !column[right]) {
			right--;
		}
		var left = right;
		while (left > 0 && column[left - 1]) {
			left--;
		}
		int minY = SIZE, maxY = -1;
		for (var x = left; x <= right; x++) {
			for (var y = 0; y < SIZE; y++) {
				if ((eyes.getRGB(x, y) >>> 24) > 40) {
					minY = Math.min(minY, y);
					maxY = Math.max(maxY, y);
				}
			}
		}
		return new double[] { (left + right + 1) / 2.0, (minY + maxY + 1) / 2.0, (right - left + 1) / 2.0,
		        (maxY - minY + 1) / 2.0 };
	}

	/** Hauteur de départ de la lanière, à gauche : celle du trait d'origine pour cette direction. */
	private static double strapStartY(BufferedImage originalBand) {
		double sum = 0;
		var count = 0;
		for (var y = 0; y < SIZE; y++) {
			for (var x = 5; x <= 9; x++) {
				if ((originalBand.getRGB(x, y) >>> 24) > 200) {
					sum += y;
					count++;
				}
			}
		}
		return sum / count;
	}

	/**
	 * Le calque du bandeau : lanière du bord gauche au bord haut-droit en passant par le
	 * cache-œil, qui recouvre l'œil droit, et ombre douce sur le corps autour.
	 */
	static BufferedImage headband(BufferedImage eyes, BufferedImage originalBand, BufferedImage silhouette) {
		var eye = rightEye(eyes);
		var coverage = new double[SIZE][SIZE];
		var color = new double[SIZE][SIZE][3];
		drawStrapAndPatch(eye, strapStartY(originalBand) + 0.5, coverage, color);

		var out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				var cov = coverage[y][x];
				var onBody = (silhouette.getRGB(x, y) >>> 24) > 0;
				var shadow = 0.0;
				if (onBody) {
					// ombre portée : la lumière vient du haut à gauche, l'ombre tombe en bas à droite
					shadow += 0.5 * (y > 0 ? coverage[y - 1][x] : 0);
					shadow += 0.25 * (y > 0 && x > 0 ? coverage[y - 1][x - 1] : 0);
					shadow += 0.15 * (x > 0 ? coverage[y][x - 1] : 0);
					shadow = Math.min(0.55, shadow);
				}
				if (!onBody) {
					cov = 0;
				}
				var alpha = cov + (1 - cov) * shadow;
				if (alpha <= 0) {
					continue;
				}
				out.setRGB(x, y, argb(clamp(alpha * 255), cov * color[y][x][0] / alpha,
				        cov * color[y][x][1] / alpha, cov * color[y][x][2] / alpha));
			}
		}
		return out;
	}

	private static void drawStrapAndPatch(double[] eye, double startY, double[][] coverage, double[][][] color) {
		var centerX = eye[0];
		var centerY = eye[1];
		// lanière en deux arcs : bord gauche → centre du patch → bord haut-droit
		var n = 300;
		var points = new double[2 * n + 1][2];
		var tangents = new double[2 * n + 1][2];
		double[][] first = { { -2, startY }, { centerX - 12, startY + 3.5 }, { centerX, centerY } };
		double[][] second = { { centerX, centerY }, { centerX + 7, centerY - 4 }, { centerX + 15, centerY - 20 } };
		for (var i = 0; i <= n; i++) {
			var t = (double) i / n;
			var u = 1 - t;
			for (var axis = 0; axis < 2; axis++) {
				points[i][axis] = u * u * first[0][axis] + 2 * u * t * first[1][axis] + t * t * first[2][axis];
				points[n + i][axis] = u * u * second[0][axis] + 2 * u * t * second[1][axis]
				        + t * t * second[2][axis];
			}
		}
		for (var i = 0; i <= 2 * n; i++) {
			var before = Math.max(0, i - 1);
			var after = Math.min(2 * n, i + 1);
			var dx = points[after][0] - points[before][0];
			var dy = points[after][1] - points[before][1];
			var length = Math.hypot(dx, dy);
			tangents[i][0] = dx / length;
			tangents[i][1] = dy / length;
		}
		var radiusX = eye[2] + PATCH_GROW + 0.8;
		var radiusY = eye[3] + PATCH_GROW - 0.3;

		var hits = new double[SIZE][SIZE];
		var sums = new double[SIZE][SIZE][3];
		for (var py = 0; py < SIZE * K; py++) {
			for (var px = 0; px < SIZE * K; px++) {
				var x = (px + 0.5) / K;
				var y = (py + 0.5) / K;
				double[] rgb = null;
				// 1. lanière : largeur régulière, un peu plus fine aux extrémités
				var best = Double.MAX_VALUE;
				var nearest = 0;
				for (var i = 0; i <= 2 * n; i++) {
					var d = (x - points[i][0]) * (x - points[i][0]) + (y - points[i][1]) * (y - points[i][1]);
					if (d < best) {
						best = d;
						nearest = i;
					}
				}
				var t = (double) nearest / (2 * n);
				var halfWidth = STRAP_HALF_WIDTH * (0.78 + 0.22 * Math.sin(Math.PI * t));
				if (Math.sqrt(best) <= halfWidth) {
					// côté éclairé en haut de la lanière
					var side = ((x - points[nearest][0]) * tangents[nearest][1]
					        - (y - points[nearest][1]) * tangents[nearest][0]) / halfWidth;
					var lum = Math.max(0, 1 - 0.95 * Math.pow(Math.abs(side - 0.35) / 1.35, 1.4));
					rgb = new double[] { 12 + lum * 105, 10 + lum * 88, 10 + lum * 78 };
				}
				// 2. cache-œil par-dessus : dôme aplati, noir
				var ex = (x - centerX) / radiusX;
				var ey = (y - centerY) / radiusY;
				var e2 = ex * ex + ey * ey;
				if (e2 <= 1) {
					var nx = ex * PATCH_FLATNESS;
					var ny = ey * PATCH_FLATNESS;
					var nz = Math.sqrt(Math.max(0.05, 1 - nx * nx - ny * ny));
					var dot = nx * LX + ny * LY + nz * LZ;
					var factor = (0.45 + 0.75 * Math.max(0, dot)) * (1 - 0.35 * e2 * e2);
					var specular = Math.pow(Math.max(0, 2 * dot * nz - LZ), 14) * 0.35 * 255;
					rgb = new double[] { 16 * factor * 2.2 + specular, 15 * factor * 2.2 + specular,
					        17 * factor * 2.2 + specular };
				}
				if (rgb == null) {
					continue;
				}
				hits[py / K][px / K] += 1;
				for (var c = 0; c < 3; c++) {
					sums[py / K][px / K][c] += Math.max(0, Math.min(255, rgb[c]));
				}
			}
		}
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				if (hits[y][x] == 0) {
					continue;
				}
				coverage[y][x] = hits[y][x] / (K * K);
				for (var c = 0; c < 3; c++) {
					color[y][x][c] = sums[y][x][c] / hits[y][x];
				}
			}
		}
	}
}
