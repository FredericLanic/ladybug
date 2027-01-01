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

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/**
 * Dessine la police des textes libGDX : une image des caractères et son index au format BMFont.
 *
 * <pre>java GeneratePolice.java DroidSans-Bold.ttf dossier-de-sortie</pre>
 */
public class GeneratePolice {
	private static final int EM = 112;
	private static final int WIDTH = 2048;
	private static final int HEIGHT = 1024;
	/** Assez d'espace pour que les images réduites ne mêlent pas deux caractères. */
	private static final int PADDING = 8;
	private static final String NAME = "ladybug-bold";

	public static void main(String[] args) throws Exception {
		var font = Font.createFont(Font.TRUETYPE_FONT, new File(args[0])).deriveFont((float) EM);
		var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
		var graphics = image.createGraphics();
		// du blanc transparent partout : réduit, un fond noir transparent griserait le bord des lettres
		graphics.setComposite(AlphaComposite.Src);
		graphics.setColor(new Color(255, 255, 255, 0));
		graphics.fillRect(0, 0, WIDTH, HEIGHT);
		graphics.setComposite(AlphaComposite.SrcOver);
		graphics.setFont(font);
		graphics.setColor(Color.WHITE);
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		var characters = draw(graphics, font);
		var metrics = graphics.getFontMetrics(font);
		graphics.dispose();

		var out = Path.of(args[1]);
		ImageIO.write(image, "png", out.resolve(NAME + ".png").toFile());
		Files.writeString(out.resolve(NAME + ".fnt"), index(metrics.getAscent(), metrics.getHeight(), characters));
	}

	/** Pose les caractères ligne après ligne et rend leur ligne d'index. */
	private static ArrayList<String> draw(Graphics2D graphics, Font font) {
		var context = new FontRenderContext(null, true, true);
		var ascent = graphics.getFontMetrics().getAscent();
		var lines = new ArrayList<String>();
		var x = PADDING;
		var y = PADDING;
		var rowHeight = 0;
		// ASCII et Latin-1, puis œ, Œ, l'apostrophe courbe et les points de suspension
		var codes = IntStream.concat(IntStream.concat(IntStream.range(32, 127), IntStream.range(160, 256)),
		        IntStream.of(0x152, 0x153, 0x2019, 0x2026)).toArray();
		for (var code : codes) {
			var vector = font.createGlyphVector(context, Character.toChars(code));
			var bounds = vector.getPixelBounds(context, 0, 0);
			if (x + bounds.width + PADDING > WIDTH) {
				x = PADDING;
				y += rowHeight + PADDING;
				rowHeight = 0;
			}
			if (y + bounds.height + PADDING > HEIGHT) {
				throw new IllegalStateException("Image trop petite pour la police");
			}
			graphics.drawGlyphVector(vector, x - bounds.x, y - bounds.y);
			lines.add("char id=%d x=%d y=%d width=%d height=%d xoffset=%d yoffset=%d xadvance=%d page=0 chnl=0".formatted(
			        code, x, y, bounds.width, bounds.height, bounds.x, ascent + bounds.y,
			        Math.round(vector.getGlyphMetrics(0).getAdvance())));
			x += bounds.width + PADDING;
			rowHeight = Math.max(rowHeight, bounds.height);
		}
		return lines;
	}

	private static String index(int ascent, int lineHeight, ArrayList<String> characters) {
		return """
		        info face="Droid Sans Bold" size=%d bold=1 italic=0 padding=0,0,0,0 spacing=%d,%d
		        common lineHeight=%d base=%d scaleW=%d scaleH=%d pages=1 packed=0
		        page id=0 file="%s.png"
		        chars count=%d
		        """.formatted(EM, PADDING, PADDING, lineHeight, ascent, WIDTH, HEIGHT, NAME, characters.size())
		        + String.join("\n", characters) + "\n";
	}
}
