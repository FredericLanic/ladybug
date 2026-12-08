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

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.kycox.game.tools.GameMainConstants;


/**
 * Léger balancement d'un fruit : il pend à sa tige (le haut de sa silhouette) et
 * oscille de quelques degrés. Deux fruits à des cases différentes ne sont pas en
 * phase.
 */
public final class FruitSway {
	/** Amplitude maximale, en degrés. */
	static final double MAX_DEGREES = 7.0;
	/** Durée d'un aller-retour complet, en millisecondes. */
	static final double PERIOD_MILLIS = 2500;
	/** Opacité minimale d'un pixel pour compter comme « du fruit » quand on cherche la tige. */
	private static final int SOLID_ALPHA = 128;

	private static final Map<Image, Point2D> PIVOTS = new ConcurrentHashMap<>();

	private FruitSway() {
	}

	/**
	 * Angle de balancement, en radians, d'un fruit dessiné à la case (x, y) en pixels
	 * à l'instant donné.
	 */
	static double angle(long millis, int x, int y) {
		var cellX = x / GameMainConstants.BLOCK_SIZE;
		var cellY = y / GameMainConstants.BLOCK_SIZE;
		var phase = ((cellX * 7 + cellY * 13) % 10) / 10.0 * 2 * Math.PI;
		return Math.toRadians(MAX_DEGREES) * Math.sin(2 * Math.PI * millis / PERIOD_MILLIS + phase);
	}

	/**
	 * Point d'attache d'un fruit : le milieu des pixels opaques de sa ligne la plus
	 * haute (la tige, ou le sommet du fruit). Au centre de l'image si elle est vide.
	 */
	static Point2D pivot(Image image) {
		return PIVOTS.computeIfAbsent(image, FruitSway::findPivot);
	}

	private static Point2D findPivot(Image image) {
		var width = image.getWidth(null);
		var height = image.getHeight(null);
		var source = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		var g2d = source.createGraphics();
		g2d.drawImage(image, 0, 0, null);
		g2d.dispose();
		for (var y = 0; y < height; y++) {
			var sum = 0;
			var count = 0;
			for (var x = 0; x < width; x++) {
				if ((source.getRGB(x, y) >>> 24) >= SOLID_ALPHA) {
					sum += x;
					count++;
				}
			}
			if (count > 0) {
				return new Point2D.Double(sum / (double) count + 0.5, y);
			}
		}
		return new Point2D.Double(width / 2.0, height / 2.0);
	}

	/**
	 * Dessine le fruit en (x, y). Si {@code swaying} est faux, il est dessiné droit,
	 * comme avant.
	 */
	public static void draw(Graphics2D g2d, Image image, int x, int y, boolean swaying) {
		if (!swaying) {
			g2d.drawImage(image, x, y, null);
			return;
		}
		var pivot = pivot(image);
		var savedTransform = g2d.getTransform();
		var savedInterpolation = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g2d.rotate(angle(System.currentTimeMillis(), x, y), x + pivot.getX(), y + pivot.getY());
		g2d.drawImage(image, x, y, null);
		g2d.setTransform(savedTransform);
		if (savedInterpolation != null) {
			g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, savedInterpolation);
		}
	}
}
