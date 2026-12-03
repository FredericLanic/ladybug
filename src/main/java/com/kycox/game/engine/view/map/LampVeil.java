package com.kycox.game.engine.view.map;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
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

	private final MazeTheme theme;
	private BufferedImage veil;

	public LampVeil(MazeTheme theme) {
		this.theme = theme;
	}

	/**
	 * Dessine le voile par-dessus ce qui vient d'être dessiné.
	 *
	 * @param width     largeur du labyrinthe, en pixels
	 * @param height    hauteur du labyrinthe, en pixels
	 * @param observers positions (coin haut gauche, en pixels) des observateurs
	 * @param radius    rayon éclairé autour de chaque observateur, en pixels
	 */
	public void draw(Graphics2D g2d, int width, int height, List<Position> observers, double radius) {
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
		var core = Math.min(0.99, Math.max(0.01, 1 - theme.lampSoftness()));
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
		var core = (float) Math.min(0.99, Math.max(0.01, 1 - theme.lampSoftness()));
		return new RadialGradientPaint(new Point2D.Double(centerX, centerY), (float) radius,
		        new float[] { 0f, core, 1f },
		        new Color[] { Color.WHITE, Color.WHITE, new Color(255, 255, 255, 0) });
	}
}
