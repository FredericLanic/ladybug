/*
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
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.imageio.ImageIO;

/**
 * Dessine les sept fruits du jeu (dessins originaux, 46 x 46, fond transparent).
 *
 * <p>Usage : {@code java doc/fruits/DessinFruits.java <dossier des fruits> [planche.png]}
 */
public class DessinFruits {
	private static final int SIZE = 46;
	/** Le dessin est fait en grand puis réduit, pour des bords doux. */
	private static final int SCALE = 8;
	private static final double FRUIT_SCALE = 20.0 / 42;

	private static final Color STEM = new Color(0x8A5A2B);
	private static final Color LEAF = new Color(0x6FCF4A);
	private static final Color LEAF_EDGE = new Color(0x2F7D2A);

	public static void main(String[] args) throws IOException {
		var directory = new File(args[0]);
		directory.mkdirs();
		var fruits = new LinkedHashMap<String, Consumer<Graphics2D>>();
		fruits.put("cherry", DessinFruits::cherry);
		fruits.put("pretzel", DessinFruits::pretzel);
		fruits.put("orange", DessinFruits::orange);
		fruits.put("strawberry", DessinFruits::strawberry);
		fruits.put("apple", DessinFruits::apple);
		fruits.put("pear", DessinFruits::pear);
		fruits.put("banana", DessinFruits::banana);
		var images = new LinkedHashMap<String, BufferedImage>();
		for (var fruit : fruits.entrySet()) {
			var image = render(fruit.getValue());
			images.put(fruit.getKey(), image);
			ImageIO.write(image, "png", new File(directory, fruit.getKey() + ".png"));
		}
		if (args.length > 1) {
			ImageIO.write(board(images), "png", new File(args[1]));
		}
	}

	private static BufferedImage render(Consumer<Graphics2D> drawing) {
		var large = new BufferedImage(SIZE * SCALE, SIZE * SCALE, BufferedImage.TYPE_INT_ARGB);
		var g = large.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.scale(SCALE, SCALE);
		// les dessins remplissent la case ; en jeu, un fruit n'en occupe que 20 pixels environ
		g.translate(SIZE / 2.0, SIZE / 2.0);
		g.scale(FRUIT_SCALE, FRUIT_SCALE);
		g.translate(-SIZE / 2.0, -SIZE / 2.0);
		drawing.accept(g);
		g.dispose();
		var small = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var out = small.createGraphics();
		out.drawImage(large.getScaledInstance(SIZE, SIZE, Image.SCALE_AREA_AVERAGING), 0, 0, null);
		out.dispose();
		return small;
	}

	/** Les fruits agrandis quatre fois, puis à leur taille réelle, sur le noir du jeu. */
	private static BufferedImage board(Map<String, BufferedImage> images) {
		var cell = SIZE * 4 + 20;
		var board = new BufferedImage(cell * 4, cell * 2 + 80, BufferedImage.TYPE_INT_ARGB);
		var g = board.createGraphics();
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, board.getWidth(), board.getHeight());
		var index = 0;
		for (var image : images.values()) {
			g.drawImage(image, index % 4 * cell + 10, index / 4 * cell + 10, SIZE * 4, SIZE * 4, null);
			g.drawImage(image, 20 + index * 90, cell * 2 + 18, null);
			index++;
		}
		g.dispose();
		return board;
	}

	/** Remplit une forme d'un dégradé éclairé en haut à gauche, puis trace son contour. */
	private static void body(Graphics2D g, Shape shape, Color light, Color main, Color dark) {
		var bounds = shape.getBounds2D();
		g.setPaint(new RadialGradientPaint((float) (bounds.getX() + bounds.getWidth() * 0.35),
		        (float) (bounds.getY() + bounds.getHeight() * 0.3),
		        (float) Math.max(bounds.getWidth(), bounds.getHeight()) * 0.75f, new float[] { 0f, 0.45f, 1f },
		        new Color[] { light, main, dark }));
		g.fill(shape);
		g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(dark.darker());
		g.draw(shape);
	}

	private static void shine(Graphics2D g, double x, double y, double width, double height) {
		g.setColor(new Color(255, 255, 255, 190));
		g.fill(new Ellipse2D.Double(x, y, width, height));
	}

	private static void stem(Graphics2D g, double x1, double y1, double cx, double cy, double x2, double y2) {
		var path = new Path2D.Double();
		path.moveTo(x1, y1);
		path.quadTo(cx, cy, x2, y2);
		g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(STEM);
		g.draw(path);
	}

	private static void leaf(Graphics2D g, double x1, double y1, double x2, double y2, double bulge) {
		var dx = x2 - x1;
		var dy = y2 - y1;
		var length = Math.hypot(dx, dy);
		var nx = -dy / length * bulge;
		var ny = dx / length * bulge;
		var path = new Path2D.Double();
		path.moveTo(x1, y1);
		path.quadTo((x1 + x2) / 2 + nx, (y1 + y2) / 2 + ny, x2, y2);
		path.quadTo((x1 + x2) / 2 - nx, (y1 + y2) / 2 - ny, x1, y1);
		g.setColor(LEAF);
		g.fill(path);
		g.setStroke(new BasicStroke(0.9f));
		g.setColor(LEAF_EDGE);
		g.draw(path);
	}

	private static void cherry(Graphics2D g) {
		stem(g, 14, 27, 16, 12, 28, 4);
		stem(g, 31, 30, 33, 16, 28, 4);
		leaf(g, 28, 5, 42, 12, 8);
		var light = new Color(0xFF8A9C);
		var main = new Color(0xE0143C);
		var dark = new Color(0x8C0626);
		body(g, new Ellipse2D.Double(4, 23, 20, 19), light, main, dark);
		body(g, new Ellipse2D.Double(22, 26, 20, 18), light, main, dark);
		shine(g, 8, 27, 5, 4);
		shine(g, 26, 30, 5, 4);
	}

	private static void pretzel(Graphics2D g) {
		var dough = new Path2D.Double();
		dough.moveTo(13, 37);
		dough.curveTo(18, 31, 24, 19, 29, 13);
		dough.curveTo(35, 6, 43, 11, 42, 21);
		dough.curveTo(41, 33, 32, 40, 23, 40);
		dough.curveTo(14, 40, 5, 33, 4, 21);
		dough.curveTo(3, 11, 11, 6, 17, 13);
		dough.curveTo(22, 19, 28, 31, 33, 37);
		strand(g, dough);
		// le premier brin repasse par-dessus au croisement
		var over = new Path2D.Double();
		over.moveTo(19.5, 27.5);
		over.curveTo(21.5, 24, 23.5, 21, 26, 17.5);
		strand(g, over);
		g.setColor(Color.WHITE);
		for (var salt : new double[][] { { 7, 17 }, { 10, 32 }, { 21, 39 }, { 33, 35 }, { 39, 22 }, { 36, 10 },
		        { 10, 9 } }) {
			g.fill(new Ellipse2D.Double(salt[0], salt[1], 2.2, 2.2));
		}
	}

	/** Un brin de pâte : bord brun, cœur doré et reflet. */
	private static void strand(Graphics2D g, Shape path) {
		var widths = new float[] { 7.6f, 5.6f, 1.8f };
		var colors = new Color[] { new Color(0x5A2A06), new Color(0xC9731C), new Color(0xF0AE4E) };
		for (var layer = 0; layer < widths.length; layer++) {
			g.setStroke(new BasicStroke(widths[layer], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.setColor(colors[layer]);
			g.draw(path);
		}
	}

	private static void orange(Graphics2D g) {
		body(g, new Ellipse2D.Double(5, 8, 36, 35), new Color(0xFFE08A), new Color(0xFF9412), new Color(0xC25400));
		g.setColor(new Color(0xB85A00));
		for (var dot : new double[][] { { 29, 20 }, { 34, 27 }, { 27, 31 }, { 17, 33 }, { 30, 37 }, { 22, 25 },
		        { 12, 27 } }) {
			g.fill(new Ellipse2D.Double(dot[0], dot[1], 1.3, 1.3));
		}
		stem(g, 23, 10, 22, 6, 24, 3);
		leaf(g, 24, 9, 38, 4, 7);
		shine(g, 11, 14, 9, 6);
	}

	private static void strawberry(Graphics2D g) {
		var path = new Path2D.Double();
		path.moveTo(23, 12);
		path.curveTo(34, 7, 45, 14, 40, 26);
		path.curveTo(36, 35, 28, 43, 23, 43);
		path.curveTo(18, 43, 10, 35, 6, 26);
		path.curveTo(1, 14, 12, 7, 23, 12);
		path.closePath();
		body(g, path, new Color(0xFF9A8A), new Color(0xF0282D), new Color(0x9C0A18));
		g.setColor(new Color(0xFFE477));
		for (var seed : new double[][] { { 12, 21 }, { 21, 22 }, { 31, 20 }, { 16, 29 }, { 26, 29 }, { 35, 25 },
		        { 21, 36 }, { 29, 35 } }) {
			g.fill(new Ellipse2D.Double(seed[0], seed[1], 1.8, 2.6));
		}
		stem(g, 23, 11, 23, 7, 25, 3);
		leaf(g, 23, 11, 9, 8, 6);
		leaf(g, 23, 11, 37, 8, 6);
		leaf(g, 23, 10, 15, 17, 5);
		leaf(g, 23, 10, 31, 17, 5);
	}

	private static void apple(Graphics2D g) {
		var path = new Path2D.Double();
		path.moveTo(23, 13);
		path.curveTo(29, 7, 43, 10, 42, 24);
		path.curveTo(41, 37, 31, 46, 23, 41);
		path.curveTo(15, 46, 5, 37, 4, 24);
		path.curveTo(3, 10, 17, 7, 23, 13);
		path.closePath();
		body(g, path, new Color(0xE6FF9C), new Color(0x8CCB1F), new Color(0x3F7A06));
		stem(g, 23, 14, 22, 7, 27, 3);
		leaf(g, 22, 9, 8, 3, 7);
		shine(g, 10, 17, 7, 9);
	}

	private static void pear(Graphics2D g) {
		var path = new Path2D.Double();
		path.moveTo(23, 8);
		path.curveTo(30, 8, 30, 16, 32, 21);
		path.curveTo(35, 26, 40, 27, 39, 34);
		path.curveTo(38, 45, 8, 45, 7, 34);
		path.curveTo(6, 27, 11, 26, 14, 21);
		path.curveTo(16, 16, 16, 8, 23, 8);
		path.closePath();
		body(g, path, new Color(0xFFF6A8), new Color(0xE8C51E), new Color(0x9C7600));
		stem(g, 23, 9, 22, 5, 26, 2);
		leaf(g, 24, 7, 37, 8, 7);
		shine(g, 14, 27, 6, 8);
	}

	private static void banana(Graphics2D g) {
		var path = new Path2D.Double();
		path.moveTo(33, 7);
		path.curveTo(46, 20, 40, 40, 17, 42);
		path.curveTo(11, 43, 4, 39, 4, 36);
		path.curveTo(20, 36, 31, 27, 29, 9);
		path.closePath();
		body(g, path, new Color(0xFFFBC0), new Color(0xFFD91A), new Color(0xB88A00));
		stem(g, 31, 8, 31, 5, 34, 3);
		g.setColor(STEM);
		g.fill(new Ellipse2D.Double(3.5, 35, 3.5, 3.5));
		g.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(new Color(0xC99A00));
		var ridge = new Path2D.Double();
		ridge.moveTo(33, 12);
		ridge.curveTo(38, 27, 27, 38, 10, 38);
		g.draw(ridge);
	}
}
