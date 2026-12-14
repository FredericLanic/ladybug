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
import com.kycox.game.engine.view.images.ImageUtils;
import com.kycox.game.engine.view.ladybug.BallLighting;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Fabrique les images des Ladybug de couleur.
 *
 * <p>Les images bleues sont les seules dessinées à la main. L'outil en tire les rouges,
 * les vertes et les violettes (même dessin, autre teinte), puis compose les images de la
 * page web avec le code du bureau : logo OX, rotation, relief. La teinte change
 * <b>avant</b> le logo, qui garde donc ses couleurs.</p>
 *
 * <pre>
 *   javac -d out modules/ladybug-swing/src/main/java/com/kycox/game/engine/view/images/ImageUtils.java \
 *       modules/ladybug-swing/src/main/java/com/kycox/game/engine/view/ladybug/BallLighting.java
 *   java -cp out tools/LadybugImages.java modules/ladybug-core/src/main/resources/images/ladybug \
 *       modules/ladybug-web/src/assets/ladybug
 * </pre>
 */
public class LadybugImages {
	/** La teinte de chaque couleur tirée du bleu, sur le cercle des couleurs (de 0 à 1). */
	private static final Map<String, Float> HUES = Map.of("red", 0f, "green", 0.33f, "purple", 0.79f);

	private static final List<String> COLORS = List.of("blue", "red", "green", "purple");

	/** Les positions de la bouche : la boule pleine, puis neuf images jusqu'à la disparition. */
	private static final List<String> POSES = List.of("upFull", "up1", "up2", "up3", "up4", "up5", "up6", "up7", "up8",
	        "up9");

	/** L'angle de chaque sens, comme LadybugCommun. */
	private static final Map<String, Integer> SIDES = Map.of("up", 0, "right", -90, "down", 180, "left", 90);

	public static void main(String[] args) throws IOException {
		if (args.length != 2) {
			throw new IllegalArgumentException("Usage : <dossier images/ladybug du cœur> <dossier des images web>");
		}
		var source = Path.of(args[0]);
		var web = Path.of(args[1]);
		recolor(source);
		var logo = read(source.resolve("skin/OXiane/OXup.gif"));
		for (var color : COLORS) {
			var folder = Files.createDirectories(web.resolve(color));
			for (var pose : POSES) {
				compose(read(source.resolve("color").resolve(color).resolve(pose + ".png")), logo, pose, folder);
			}
		}
	}

	private static void recolor(Path source) throws IOException {
		for (var hue : HUES.entrySet()) {
			var folder = Files.createDirectories(source.resolve("color").resolve(hue.getKey()));
			for (var pose : POSES) {
				var blue = read(source.resolve("color/blue").resolve(pose + ".png"));
				write(withHue(blue, hue.getValue()), folder.resolve(pose + ".png"));
			}
		}
	}

	/** La même image dans une autre teinte : la saturation, la clarté et la transparence restent. */
	private static BufferedImage withHue(BufferedImage image, float hue) {
		var result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (var y = 0; y < image.getHeight(); y++) {
			for (var x = 0; x < image.getWidth(); x++) {
				var argb = image.getRGB(x, y);
				var hsb = Color.RGBtoHSB((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, null);
				result.setRGB(x, y, (argb & 0xFF000000) | (Color.HSBtoRGB(hue, hsb[1], hsb[2]) & 0xFFFFFF));
			}
		}
		return result;
	}

	private static void compose(BufferedImage body, BufferedImage logo, String pose, Path folder) throws IOException {
		var name = "upFull".equals(pose) ? "ladybug" : "ladybugUp" + pose.substring(2);
		var withLogo = ImageUtils.appendImages(body, logo);
		for (var side : SIDES.entrySet()) {
			var lit = BallLighting.apply(ImageUtils.rotateImage(withLogo, side.getValue()));
			write((BufferedImage) lit, folder.resolve(name + "-" + side.getKey() + ".png"));
		}
	}

	private static BufferedImage read(Path path) throws IOException {
		var image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new IOException("Image illisible : " + path);
		}
		return image;
	}

	private static void write(BufferedImage image, Path path) throws IOException {
		ImageIO.write(image, "png", new File(path.toString()));
	}
}
