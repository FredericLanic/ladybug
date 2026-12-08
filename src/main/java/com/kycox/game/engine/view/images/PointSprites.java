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

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gommes, mégagomme et point de régénération dessinés comme des billes brillantes,
 * avec la même lumière que les personnages (haut à gauche, ombre en bas à droite).
 * Tout est généré par code : pas d'image à fournir, et la couleur du point de
 * régénération suit le thème du labyrinthe. Les images sont gardées en mémoire.
 */
public final class PointSprites {
	/** Côté des images (en pixels) : assez pour la mégagomme à son maximum et son halo. */
	static final int SIZE = 21;
	/** Diamètre de la gomme simple. */
	static final double GUM_DIAMETER = 11;
	/** Diamètre de la mégagomme au plus petit et au plus gros de sa pulsation. */
	static final double MEGA_MIN_DIAMETER = 14;
	static final double MEGA_MAX_DIAMETER = 18;
	static final double REVIVER_DIAMETER = 13;
	/** Durée d'une pulsation complète de la mégagomme, en millisecondes. */
	static final long PULSE_MILLIS = 1000;
	/** Nombre d'images calculées pour une pulsation. */
	static final int PULSE_FRAMES = 8;

	private static final Color GUM_COLOR = new Color(255, 200, 40);
	private static final Color MEGA_COLOR = new Color(255, 195, 35);
	/** Lumière venant du haut à gauche (vecteur non normalisé), comme BallLighting. */
	private static final double LIGHT_X = -0.5;
	private static final double LIGHT_Y = -0.6;
	private static final double LIGHT_Z = 0.35;
	/** Sur-échantillonnage : chaque pixel est calculé sur 8 × 8 points pour des bords lisses. */
	private static final int SUPERSAMPLING = 8;
	private static final double AMBIENT = 0.45;
	private static final double DIFFUSE = 0.85;
	private static final double SPECULAR_POWER = 30;
	/** Épaisseur du halo autour de la mégagomme et du point de régénération, en pixels. */
	private static final double HALO_WIDTH = 2.5;

	private static final BufferedImage GUM = bead(GUM_DIAMETER, GUM_COLOR, 0.7, 0);
	private static final BufferedImage[] MEGA_FRAMES = megaFrames();
	private static final Map<Integer, BufferedImage> REVIVERS = new ConcurrentHashMap<>();

	private PointSprites() {
	}

	/** La gomme simple. */
	public static BufferedImage gum() {
		return GUM;
	}

	/** L'image de la mégagomme à l'instant donné : elle gonfle et se dégonfle en boucle. */
	public static BufferedImage megaGum(long millis) {
		return MEGA_FRAMES[frameIndex(millis)];
	}

	/** Le point de régénération des fantômes : une sphère de la couleur du thème. */
	public static BufferedImage reviver(Color themeColor) {
		return REVIVERS.computeIfAbsent(themeColor.getRGB(), rgb -> bead(REVIVER_DIAMETER, themeColor, 0.9, 0.6));
	}

	/** Image de la pulsation : 0 au plus petit, puis jusqu'au plus gros à mi-parcours, puis retour. */
	static int frameIndex(long millis) {
		var phase = Math.floorMod(millis, PULSE_MILLIS) / (double) PULSE_MILLIS;
		var pulse = (1 - Math.cos(2 * Math.PI * phase)) / 2;
		return (int) Math.round(pulse * (PULSE_FRAMES - 1));
	}

	private static BufferedImage[] megaFrames() {
		var frames = new BufferedImage[PULSE_FRAMES];
		for (var i = 0; i < PULSE_FRAMES; i++) {
			var pulse = i / (double) (PULSE_FRAMES - 1);
			var diameter = MEGA_MIN_DIAMETER + (MEGA_MAX_DIAMETER - MEGA_MIN_DIAMETER) * pulse;
			frames[i] = bead(diameter, MEGA_COLOR, 1.0 + 0.2 * pulse, 0.5 + 0.4 * pulse);
		}
		return frames;
	}

	/**
	 * Une bille centrée dans l'image : éclairage diffus, reflet blanc (force
	 * {@code specular}) et, si {@code halo} &gt; 0, un halo flou de sa couleur autour.
	 */
	private static BufferedImage bead(double diameter, Color base, double specular, double halo) {
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var norm = Math.sqrt(LIGHT_X * LIGHT_X + LIGHT_Y * LIGHT_Y + LIGHT_Z * LIGHT_Z);
		var lx = LIGHT_X / norm;
		var ly = LIGHT_Y / norm;
		var lz = LIGHT_Z / norm;
		var center = SIZE / 2.0;
		var radius = diameter / 2;
		var samples = SUPERSAMPLING * SUPERSAMPLING;
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				double red = 0;
				double green = 0;
				double blue = 0;
				double alpha = 0;
				for (var sy = 0; sy < SUPERSAMPLING; sy++) {
					for (var sx = 0; sx < SUPERSAMPLING; sx++) {
						var px = x + (sx + 0.5) / SUPERSAMPLING - center;
						var py = y + (sy + 0.5) / SUPERSAMPLING - center;
						var distance = Math.hypot(px, py);
						if (distance <= radius) {
							var nx = px / radius;
							var ny = py / radius;
							var nz = Math.sqrt(Math.max(0, 1 - nx * nx - ny * ny));
							var dot = nx * lx + ny * ly + nz * lz;
							var factor = AMBIENT + DIFFUSE * Math.max(0, dot);
							var shine = Math.pow(Math.max(0, 2 * dot * nz - lz), SPECULAR_POWER) * specular;
							red += base.getRed() * factor + 255 * shine;
							green += base.getGreen() * factor + 255 * shine;
							blue += base.getBlue() * factor + 255 * shine;
							alpha += 1;
						} else if (halo > 0 && distance <= radius + HALO_WIDTH) {
							var weight = halo * (1 - (distance - radius) / HALO_WIDTH) * 0.5;
							red += base.getRed() * weight;
							green += base.getGreen() * weight;
							blue += base.getBlue() * weight;
							alpha += weight;
						}
					}
				}
				if (alpha > 0) {
					var coverage = Math.min(1, alpha / samples);
					image.setRGB(x, y, (channel(coverage * 255) << 24) | (channel(red / alpha) << 16)
					        | (channel(green / alpha) << 8) | channel(blue / alpha));
				}
			}
		}
		return image;
	}

	private static int channel(double value) {
		return (int) Math.max(0, Math.min(255, Math.round(value)));
	}
}
