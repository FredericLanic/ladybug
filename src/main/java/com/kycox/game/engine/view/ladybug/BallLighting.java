package com.kycox.game.engine.view.ladybug;

import java.awt.AlphaComposite;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Donne à Ladybug un air de boule : un éclairage venu du <b>haut à gauche</b>
 * de l'écran, à poser sur l'image <b>après</b> sa rotation.
 *
 * <p>La lumière est la même que celle des fantômes : le reflet est en haut à
 * gauche et l'ombre en bas à droite, quelle que soit la direction de Ladybug.
 * L'éclairage est un calque à part : un voile noir pour l'ombre et un voile
 * blanc pour le reflet, dessinés en mode « sur l'existant » : seuls les pixels
 * déjà opaques (la boule, sa bouche, le skin) en sont touchés.</p>
 *
 * <p>La sphère est centrée dans l'image et occupe toute sa largeur, comme la
 * boule pleine {@code upFull} : tous les battements de l'animation partagent la
 * même lumière. Le calque ne dépend que de la taille de l'image, il est gardé
 * en mémoire.</p>
 */
public final class BallLighting {
	/**
	 * Lumière venant du haut à gauche de l'écran (vecteur non normalisé) : même
	 * direction que celle des fantômes (SpriteVolume), pour que l'ombre tombe
	 * toujours en bas à droite, quelle que soit la direction du personnage.
	 */
	private static final double LIGHT_X = -0.5;
	private static final double LIGHT_Y = -0.6;
	private static final double LIGHT_Z = 0.62;
	/** Part de l'ombre : 0 = aucune. L'ombre la plus forte laisse ce reste de lumière. */
	private static final double AMBIENT = 0.42;
	private static final double DIFFUSE = 0.78;
	private static final double SPECULAR_POWER = 22;
	private static final double SPECULAR_STRENGTH = 0.6;
	/** Le bord de la sphère n'est jamais tout à fait noir. */
	private static final double MAX_NORMAL_LENGTH = 0.97;

	private static final Map<Long, Overlay> OVERLAYS = new ConcurrentHashMap<>();

	private BallLighting() {
	}

	/** Les deux calques de lumière, de la taille de l'image. */
	private record Overlay(BufferedImage shadow, BufferedImage light) {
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
		var overlay = OVERLAYS.computeIfAbsent(((long) width << 32) | height, key -> createOverlay(width, height));
		var lit = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		var g2d = lit.createGraphics();
		g2d.drawImage(image, 0, 0, null);
		g2d.setComposite(AlphaComposite.SrcAtop);
		g2d.drawImage(overlay.shadow(), 0, 0, null);
		g2d.drawImage(overlay.light(), 0, 0, null);
		g2d.dispose();
		return lit;
	}

	private static Overlay createOverlay(int width, int height) {
		var shadow = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		var light = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		var norm = Math.sqrt(LIGHT_X * LIGHT_X + LIGHT_Y * LIGHT_Y + LIGHT_Z * LIGHT_Z);
		var lx = LIGHT_X / norm;
		var ly = LIGHT_Y / norm;
		var lz = LIGHT_Z / norm;
		var centerX = width / 2.0;
		var centerY = height / 2.0;
		var radius = Math.min(width, height) / 2.0;
		for (var y = 0; y < height; y++) {
			for (var x = 0; x < width; x++) {
				var nx = (x + 0.5 - centerX) / radius;
				var ny = (y + 0.5 - centerY) / radius;
				var length = Math.hypot(nx, ny);
				if (length > MAX_NORMAL_LENGTH) {
					nx = nx / length * MAX_NORMAL_LENGTH;
					ny = ny / length * MAX_NORMAL_LENGTH;
					length = MAX_NORMAL_LENGTH;
				}
				var nz = Math.sqrt(1 - length * length);
				var dot = nx * lx + ny * ly + nz * lz;
				var factor = AMBIENT + DIFFUSE * Math.max(0, dot);
				var specular = Math.pow(Math.max(0, 2 * dot * nz - lz), SPECULAR_POWER) * SPECULAR_STRENGTH;
				// factor < 1 : on assombrit (noir) ; factor > 1 : on éclaircit (blanc) ; le reflet s'ajoute
				shadow.setRGB(x, y, argb(Math.max(0, 1 - factor), 0));
				light.setRGB(x, y, argb(Math.max(0, factor - 1) * 0.5 + specular, 255));
			}
		}
		return new Overlay(shadow, light);
	}

	private static int argb(double alpha, int gray) {
		var a = (int) Math.round(Math.min(1, Math.max(0, alpha)) * 255);
		return (a << 24) | (gray << 16) | (gray << 8) | gray;
	}
}
