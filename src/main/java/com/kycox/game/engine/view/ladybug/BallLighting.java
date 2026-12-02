package com.kycox.game.engine.view.ladybug;

import java.awt.AlphaComposite;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Donne à Ladybug un air de boule : un éclairage venu de l'<b>arrière-gauche</b>
 * de la tête, à poser sur l'image « vers le haut » <b>avant</b> sa rotation.
 *
 * <p>Le jeu tourne cette image de 0°, 90°, -90° ou 180° selon la direction, et
 * la bouche est ouverte vers le haut. Le reflet est donc dessiné en bas à gauche
 * de l'image (le dos de Ladybug) : la rotation l'emmène avec la tête, et il n'est
 * jamais coupé par la bouche. L'éclairage est un calque à part : un voile noir
 * pour l'ombre et un voile blanc pour le reflet, dessinés en mode « sur
 * l'existant » : seuls les pixels déjà opaques (la boule, sa bouche, le skin) en
 * sont touchés.</p>
 *
 * <p>La sphère est centrée dans l'image et occupe toute sa largeur, comme la
 * boule pleine {@code upFull} : tous les battements de l'animation partagent la
 * même lumière. Le calque ne dépend que de la taille de l'image, il est gardé
 * en mémoire.</p>
 */
public final class BallLighting {
	/**
	 * Lumière venant de l'arrière-gauche de la tête (le bas de l'image « vers le
	 * haut »), un peu vers l'avant de l'écran (vecteur non normalisé).
	 */
	private static final double LIGHT_X = -0.3;
	private static final double LIGHT_Y = 0.6;
	private static final double LIGHT_Z = 0.65;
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
