package com.kycox.game.engine.view.map;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.tools.Position;

/**
 * Le voile noir du mode lampe (7E-3). Il couvre tout le labyrinthe, et chaque
 * observateur y perce un trou rond : lumière pleine au centre, puis un dégradé
 * jusqu'au bord. La part du rayon qui s'estompe se règle dans
 * {@link MazeTheme#lampSoftness()}. Les trous de plusieurs observateurs se
 * combinent (la vue est l'union de ce que voit chaque joueur).
 */
@GuiComponent
public class LampVeil {

	/** Au-delà du rayon plus cette marge (en pixels), le noir est peint uni. */
	private static final double EXACT_BLACK_MARGIN = 2;

	private final MazeTheme theme;
	private BufferedImage veil;

	public LampVeil(MazeTheme theme) {
		this.theme = theme;
	}

	/**
	 * Dessine le voile par-dessus ce qui vient d'être dessiné.
	 *
	 * <p>Avec un seul observateur (le cas courant), le voile est peint directement, d'un
	 * seul dégradé : aucune image intermédiaire. Une image réutilisée d'un battement à
	 * l'autre pouvait, sur Mac, partir vide le temps d'une image au moment où Java la
	 * confiait à la carte graphique : tout le niveau apparaissait en éclair. Avec
	 * plusieurs observateurs (écran partagé), leurs trous doivent se combiner : on passe
	 * par une image.</p>
	 *
	 * @param width     largeur du labyrinthe, en pixels
	 * @param height    hauteur du labyrinthe, en pixels
	 * @param observers positions (coin haut gauche, en pixels) des observateurs
	 * @param radius    rayon éclairé autour de chaque observateur, en pixels
	 */
	public void draw(Graphics2D g2d, int width, int height, List<Position> observers, double radius) {
		if (observers.size() == 1) {
			drawDirect(g2d, width, height, observers.get(0), radius);
		} else {
			drawWithImage(g2d, width, height, observers, radius);
		}
	}

	/**
	 * Un seul observateur : un dégradé transparent au centre et noir au bord, étendu à tout le
	 * labyrinthe (au-delà du rayon, le dernier ton se prolonge), donc sans aucun pixel oublié.
	 * Puis un noir uni loin du cercle, pour un noir exact (le dégradé s'en approche à 1/255 près).
	 */
	void drawDirect(Graphics2D g2d, int width, int height, Position observer, double radius) {
		var half = GameMainConstants.BLOCK_SIZE / 2.0;
		var centerX = observer.x() + half;
		var centerY = observer.y() + half;
		var transparent = new Color(0, 0, 0, 0);
		var previousPaint = g2d.getPaint();
		g2d.setPaint(new RadialGradientPaint(new Point2D.Double(centerX, centerY), (float) radius,
		        new float[] { 0f, core(), 1f }, new Color[] { transparent, transparent, Color.BLACK }));
		g2d.fillRect(0, 0, width, height);
		var beyond = radius + EXACT_BLACK_MARGIN;
		var outside = new Area(new Rectangle(0, 0, width, height));
		outside.subtract(new Area(new Ellipse2D.Double(centerX - beyond, centerY - beyond, 2 * beyond, 2 * beyond)));
		g2d.setColor(Color.BLACK);
		g2d.fill(outside);
		g2d.setPaint(previousPaint);
	}

	/** Plusieurs observateurs : un voile noir dans une image, percé d'un trou par observateur. */
	void drawWithImage(Graphics2D g2d, int width, int height, List<Position> observers, double radius) {
		if (veil == null || veil.getWidth() != width || veil.getHeight() != height) {
			veil = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		}
		var g = veil.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setComposite(AlphaComposite.Src);
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, width, height);
		g.setComposite(AlphaComposite.DstOut);
		var half = GameMainConstants.BLOCK_SIZE / 2.0;
		for (var observer : observers) {
			var centerX = observer.x() + half;
			var centerY = observer.y() + half;
			g.setPaint(hole(centerX, centerY, radius));
			g.fillOval((int) Math.floor(centerX - radius), (int) Math.floor(centerY - radius),
			        (int) Math.ceil(2 * radius), (int) Math.ceil(2 * radius));
		}
		g.dispose();
		g2d.drawImage(veil, 0, 0, null);
	}

	/** Part du rayon en pleine lumière, entre 0,01 et 0,99 (le reste est le dégradé). */
	private float core() {
		return (float) Math.min(0.99, Math.max(0.01, 1 - theme.lampSoftness()));
	}

	/**
	 * Lumière reçue en un point, de 0 (noir) à 1 (pleine lumière) : la même que celle du voile
	 * dessiné par {@link #draw}. Sert à faire apparaître un fantôme en fondu au bord du cercle
	 * au lieu de le faire surgir en pleine lumière.
	 *
	 * @param observers positions (coin haut gauche, en pixels) des observateurs
	 * @param radius    rayon éclairé autour de chaque observateur, en pixels
	 * @param point     position (coin haut gauche, en pixels) du point mesuré
	 */
	public double lightAt(List<Position> observers, double radius, Position point) {
		var core = core();
		var dark = 1.0;
		for (var observer : observers) {
			var distance = observer.distance(point);
			var hole = distance <= core * radius ? 1.0 : distance >= radius ? 0.0 : (radius - distance) / (radius * (1 - core));
			dark *= 1 - hole;
		}
		return 1 - dark;
	}

	/** Dégradé du trou : opaque jusqu'au cœur lumineux, puis transparent au bord. */
	private RadialGradientPaint hole(double centerX, double centerY, double radius) {
		var core = core();
		return new RadialGradientPaint(new Point2D.Double(centerX, centerY), (float) radius,
		        new float[] { 0f, core, 1f },
		        new Color[] { Color.WHITE, Color.WHITE, new Color(255, 255, 255, 0) });
	}
}
