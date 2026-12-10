package com.kycox.game.engine.view.fps;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Le dessin d'un fantôme vu de face (prototype FPS) : un dôme, une jupe à trois pieds et deux
 * yeux. Effrayé, il a deux petits yeux blancs et une bouche en zigzag.
 * <p>
 * Le dessin est écrit dans un carré de côté 2 centré sur l'origine (de -1 à 1), puis agrandi au
 * rayon voulu : le même dessin sert de loin comme de près.
 */
final class GhostSilhouette {
	/** Un pied de la jupe : un tiers de la largeur du fantôme. */
	private static final double FOOT = 2.0 / 3;
	private static final Path2D BODY = createBody();
	private static final Color PUPIL = new Color(20, 30, 160);

	private GhostSilhouette() {
	}

	/** Le corps : un demi-cercle en haut, des côtés droits et une jupe aux bords ondulés. */
	private static Path2D createBody() {
		var path = new Path2D.Double();
		path.moveTo(-1, 1);
		path.lineTo(-1, 0);
		// de la gauche vers la droite en passant par le haut (sens des aiguilles d'une montre : extent négatif)
		path.append(new Arc2D.Double(-1, -1, 2, 2, 180, -180, Arc2D.OPEN), true);
		path.lineTo(1, 1);
		for (var i = 0; i < 3; i++) {
			var endX = 1 - (i + 1) * FOOT;
			path.quadTo(endX + FOOT / 2, 0.62, endX, 1);
		}
		path.closePath();
		return path;
	}

	/**
	 * Dessine le fantôme.
	 *
	 * @param g2d    où dessiner (la zone de découpe éventuelle est respectée)
	 * @param centerX abscisse du centre, en pixels
	 * @param centerY ordonnée du centre, en pixels
	 * @param radius  demi-largeur du fantôme, en pixels
	 * @param body    couleur du corps, déjà assombrie selon la distance
	 * @param scared  vrai pour un fantôme effrayé (yeux et bouche de peur)
	 * @param light   luminosité selon la distance (1 = pleine lumière), pour assombrir yeux et bouche
	 */
	static void draw(Graphics2D g2d, double centerX, double centerY, double radius, Color body, boolean scared,
	        double light) {
		var g = (Graphics2D) g2d.create();
		g.translate(centerX, centerY);
		g.scale(radius, radius);
		g.setColor(body);
		g.fill(BODY);
		g.setColor(FpsRenderer.shade(Color.WHITE, light));
		if (scared) {
			g.fill(new Ellipse2D.Double(-0.5, -0.35, 0.24, 0.24));
			g.fill(new Ellipse2D.Double(0.26, -0.35, 0.24, 0.24));
			g.setStroke(new BasicStroke(0.08f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			var mouth = new Path2D.Double();
			mouth.moveTo(-0.6, 0.4);
			mouth.lineTo(-0.3, 0.2);
			mouth.lineTo(0, 0.4);
			mouth.lineTo(0.3, 0.2);
			mouth.lineTo(0.6, 0.4);
			g.draw(mouth);
		} else {
			g.fill(new Ellipse2D.Double(-0.62, -0.42, 0.5, 0.62));
			g.fill(new Ellipse2D.Double(0.12, -0.42, 0.5, 0.62));
			g.setColor(FpsRenderer.shade(PUPIL, light));
			g.fill(new Ellipse2D.Double(-0.47, -0.17, 0.28, 0.34));
			g.fill(new Ellipse2D.Double(0.19, -0.17, 0.28, 0.34));
		}
		g.dispose();
	}
}
