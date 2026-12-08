/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.engine.view.images;

import java.awt.Image;
import java.awt.image.BufferedImage;

/**
 * Donne du volume à un fruit avec la même lumière que Ladybug et les fantômes
 * (haut à gauche, ombre en bas à droite).
 *
 * <p>Un fruit n'est pas une sphère : la « hauteur » de chaque pixel est son
 * opacité floutée, ce qui bombe le centre de la silhouette et creuse ses bords.
 * Les pentes donnent les normales, puis un éclairage diffus et un petit reflet
 * sont appliqués. Les pixels transparents restent transparents.</p>
 */
public final class FruitLighting {
	/** Lumière venant du haut à gauche (vecteur non normalisé), comme BallLighting. */
	private static final double LIGHT_X = -0.5;
	private static final double LIGHT_Y = -0.6;
	private static final double LIGHT_Z = 0.35;
	/** Rayon du flou de boîte (en pixels) et nombre de passes : presque un flou gaussien. */
	private static final int BLUR_RADIUS = 3;
	private static final int BLUR_PASSES = 3;
	/** Force des pentes : plus elle est grande, plus le fruit est bombé. */
	private static final double RELIEF = 6.0;
	private static final double AMBIENT = 0.55;
	private static final double DIFFUSE = 0.6;
	private static final double SPECULAR_POWER = 22;
	private static final double SPECULAR_STRENGTH = 0.35;

	private FruitLighting() {
	}

	/**
	 * Renvoie une copie de l'image éclairée ; l'image reçue n'est pas modifiée.
	 */
	public static Image apply(Image image) {
		var width = image.getWidth(null);
		var height = image.getHeight(null);
		if (width <= 0 || height <= 0) {
			return image;
		}
		var source = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		var g2d = source.createGraphics();
		g2d.drawImage(image, 0, 0, null);
		g2d.dispose();

		var heights = blurredOpacity(source);
		var norm = Math.sqrt(LIGHT_X * LIGHT_X + LIGHT_Y * LIGHT_Y + LIGHT_Z * LIGHT_Z);
		var lx = LIGHT_X / norm;
		var ly = LIGHT_Y / norm;
		var lz = LIGHT_Z / norm;
		var lit = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		for (var y = 0; y < height; y++) {
			for (var x = 0; x < width; x++) {
				var argb = source.getRGB(x, y);
				if ((argb >>> 24) == 0) {
					continue;
				}
				var slopeX = (heights[y][Math.min(width - 1, x + 1)] - heights[y][Math.max(0, x - 1)]) / 2 * RELIEF;
				var slopeY = (heights[Math.min(height - 1, y + 1)][x] - heights[Math.max(0, y - 1)][x]) / 2 * RELIEF;
				var length = Math.sqrt(slopeX * slopeX + slopeY * slopeY + 1);
				var nz = 1 / length;
				var dot = -slopeX / length * lx - slopeY / length * ly + nz * lz;
				var factor = AMBIENT + DIFFUSE * Math.max(0, dot);
				var specular = Math.pow(Math.max(0, 2 * dot * nz - lz), SPECULAR_POWER) * SPECULAR_STRENGTH;
				var dark = Math.max(0, 1 - factor);
				var white = Math.min(1, Math.max(0, factor - 1) * 0.5 + specular);
				lit.setRGB(x, y, shade(argb, dark, white));
			}
		}
		return lit;
	}

	/** Assombrit puis éclaircit une couleur ; garde son opacité. */
	private static int shade(int argb, double dark, double white) {
		var red = channel((argb >> 16) & 255, dark, white);
		var green = channel((argb >> 8) & 255, dark, white);
		var blue = channel(argb & 255, dark, white);
		return (argb & 0xFF000000) | (red << 16) | (green << 8) | blue;
	}

	private static int channel(int value, double dark, double white) {
		return (int) Math.max(0, Math.min(255, Math.round(value * (1 - dark) + 255 * white)));
	}

	/** Opacité (0 à 1) de chaque pixel, floutée plusieurs fois : la « hauteur » du fruit. */
	private static double[][] blurredOpacity(BufferedImage source) {
		var width = source.getWidth();
		var height = source.getHeight();
		var heights = new double[height][width];
		for (var y = 0; y < height; y++) {
			for (var x = 0; x < width; x++) {
				heights[y][x] = (source.getRGB(x, y) >>> 24) / 255.0;
			}
		}
		for (var pass = 0; pass < BLUR_PASSES; pass++) {
			heights = boxBlur(heights, width, height);
		}
		return heights;
	}

	private static double[][] boxBlur(double[][] heights, int width, int height) {
		var blurred = new double[height][width];
		var count = (2 * BLUR_RADIUS + 1) * (2 * BLUR_RADIUS + 1);
		for (var y = 0; y < height; y++) {
			for (var x = 0; x < width; x++) {
				var sum = 0.0;
				for (var dy = -BLUR_RADIUS; dy <= BLUR_RADIUS; dy++) {
					for (var dx = -BLUR_RADIUS; dx <= BLUR_RADIUS; dx++) {
						var nx = x + dx;
						var ny = y + dy;
						if (nx >= 0 && ny >= 0 && nx < width && ny < height) {
							sum += heights[ny][nx];
						}
					}
				}
				blurred[y][x] = sum / count;
			}
		}
		return blurred;
	}
}
