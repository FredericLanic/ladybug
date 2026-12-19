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
package com.kycox.game.engine.view.images;

import java.awt.Image;
import java.awt.image.BufferedImage;

/**
 * Outils d'images pour l'affichage : superposer, redimensionner et tourner.
 */
public final class ImageUtils {
	/**
	 * Superpose deux images : le premier plan est dessiné par-dessus le fond, à
	 * la taille du fond.
	 */
	public static Image appendImages(Image background, Image foreground) {
		var merged = toArgb(background);
		var graphics2D = merged.createGraphics();
		graphics2D.drawImage(foreground, 0, 0, null);
		graphics2D.dispose();
		return merged;
	}

	/**
	 * Redimensionne une image à la taille demandée, sans transparence.
	 * <p>
	 * Méthode décrite sur https://www.baeldung.com/java-resize-image
	 */
	public static Image resizeImage(Image originalImage, int targetWidth, int targetHeight) {
		var resizedImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
		var graphics2D = resizedImage.createGraphics();
		graphics2D.drawImage(originalImage, 0, 0, targetWidth, targetHeight, null);
		graphics2D.dispose();
		return resizedImage;
	}

	/**
	 * Tourne une image autour de son centre. Un angle positif tourne dans le sens
	 * inverse des aiguilles d'une montre : à 90 degrés, le haut de l'image passe
	 * à gauche.
	 * <p>
	 * L'image tournée est assez grande pour contenir toute l'image de départ.
	 * Chaque pixel prend la couleur du pixel le plus proche dans l'image de
	 * départ, sans lissage : les contours restent nets.
	 */
	public static Image rotateImage(Image image, int angleInDegrees) {
		var source = toArgb(image);
		var rotation = Rotation.ofDegrees(angleInDegrees);
		var rotated = new BufferedImage(rotation.rotatedWidth(source), rotation.rotatedHeight(source),
		        BufferedImage.TYPE_INT_ARGB);
		copyRotatedPixels(source, rotated, rotation);
		return rotated;
	}

	private static BufferedImage toArgb(Image image) {
		var argb = new BufferedImage(image.getWidth(null), image.getHeight(null), BufferedImage.TYPE_INT_ARGB);
		var graphics2D = argb.createGraphics();
		graphics2D.drawImage(image, 0, 0, null);
		graphics2D.dispose();
		return argb;
	}

	/**
	 * Parcourt l'image tournée et va chercher, pour chaque pixel, le pixel
	 * correspondant dans l'image de départ ; hors de l'image de départ, le pixel
	 * reste transparent.
	 */
	private static void copyRotatedPixels(BufferedImage source, BufferedImage rotated, Rotation rotation) {
		var sourceCenterX = source.getWidth() / 2;
		var sourceCenterY = source.getHeight() / 2;
		var rotatedCenterX = rotated.getWidth() / 2;
		var rotatedCenterY = rotated.getHeight() / 2;
		for (var y = 0; y < rotated.getHeight(); y++) {
			for (var x = 0; x < rotated.getWidth(); x++) {
				var dx = x - rotatedCenterX;
				var dy = y - rotatedCenterY;
				var sourceX = (int) Math.round(sourceCenterX + dx * rotation.cos() - dy * rotation.sin());
				var sourceY = (int) Math.round(sourceCenterY + dx * rotation.sin() + dy * rotation.cos());
				if (contains(source, sourceX, sourceY)) {
					rotated.setRGB(x, y, source.getRGB(sourceX, sourceY));
				}
			}
		}
	}

	private static boolean contains(BufferedImage image, int x, int y) {
		return x >= 0 && x < image.getWidth() && y >= 0 && y < image.getHeight();
	}

	/** Cosinus et sinus d'un angle de rotation. */
	private record Rotation(double cos, double sin) {
		static Rotation ofDegrees(int angleInDegrees) {
			var radians = Math.toRadians(angleInDegrees);
			return new Rotation(Math.cos(radians), Math.sin(radians));
		}

		/** Largeur du cadre qui contient l'image tournée. */
		int rotatedWidth(BufferedImage source) {
			return (int) (source.getWidth() * Math.abs(cos) + source.getHeight() * Math.abs(sin));
		}

		/** Hauteur du cadre qui contient l'image tournée. */
		int rotatedHeight(BufferedImage source) {
			return (int) (source.getWidth() * Math.abs(sin) + source.getHeight() * Math.abs(cos));
		}
	}

	private ImageUtils() {
	}
}
