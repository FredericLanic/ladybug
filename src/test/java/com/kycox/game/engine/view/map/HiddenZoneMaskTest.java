package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.engine.view.VisibilityRule;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/** Les zones cachées sont noires de l'extérieur, et se révèlent autour d'un personnage qui y est (chemins cachés). */
class HiddenZoneMaskTest {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** Corridor caché de (3,3) à (7,3), comme dans {@code demo/hidden-demo.txt}. */
	private static final Set<Position> HIDDEN = Set.of(new Position(3, 3), new Position(4, 3), new Position(5, 3),
	        new Position(6, 3), new Position(7, 3));

	private static MazeSnapshot maze() {
		return new MazeSnapshot(1, 11, 7, List.of(), List.of(), HIDDEN);
	}

	private static BufferedImage draw(Position... observers) {
		var image = new BufferedImage(11 * BLOCK, 7 * BLOCK, BufferedImage.TYPE_INT_RGB);
		var g = image.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		// lampe éteinte : la zone reste cachée quand même
		var visibility = new VisibilityRule(true, List.of(observers), Perception.STANDARD);
		new HiddenZoneMask().draw(g, maze(), visibility);
		g.dispose();
		return image;
	}

	private static boolean isBlack(BufferedImage image, int x, int y) {
		var p = Utils.convertBlockPointToGraphicPoint(new Position(x, y));
		return (image.getRGB(p.x() + BLOCK / 2, p.y() + BLOCK / 2) & 0xFFFFFF) == 0;
	}

	@Test
	@DisplayName("Personne dans la zone : toute la zone est noire, le reste est intact")
	void zoneIsBlackFromTheOutside() {
		var image = draw(Utils.convertBlockPointToGraphicPoint(new Position(1, 1)));

		HIDDEN.forEach(cell -> assertThat(isBlack(image, cell.x(), cell.y())).isTrue());
		assertThat(isBlack(image, 1, 1)).isFalse();
		assertThat(isBlack(image, 2, 3)).isFalse(); // la porte n'est pas dans la zone
	}

	@Test
	@DisplayName("Un personnage dans la zone voit une case autour de lui, pas plus")
	void aCharacterInsideSeesOneCellAround() {
		var image = draw(Utils.convertBlockPointToGraphicPoint(new Position(5, 3)));

		assertThat(isBlack(image, 4, 3)).isFalse();
		assertThat(isBlack(image, 5, 3)).isFalse();
		assertThat(isBlack(image, 6, 3)).isFalse();
		assertThat(isBlack(image, 3, 3)).isTrue();
		assertThat(isBlack(image, 7, 3)).isTrue();
	}

	@Test
	@DisplayName("Un personnage près de la zone, mais dehors, ne la révèle pas")
	void aCharacterOutsideDoesNotRevealTheZone() {
		var image = draw(Utils.convertBlockPointToGraphicPoint(new Position(1, 3)));

		assertThat(isBlack(image, 3, 3)).isTrue();
	}

	@Test
	@DisplayName("Mode debug : chaque case cachée est cerclée de rouge sur 3 pixels, le centre n'est pas touché")
	void debugOutlinesAreRedAndThreePixelsWide() {
		var image = new BufferedImage(11 * BLOCK, 7 * BLOCK, BufferedImage.TYPE_INT_RGB);
		var g = image.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		new HiddenZoneMask().drawDebugOutlines(g, maze());
		g.dispose();

		var corner = Utils.convertBlockPointToGraphicPoint(new Position(3, 3));
		assertThat(image.getRGB(corner.x() + 1, corner.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFF0000);
		assertThat(image.getRGB(corner.x() + 2, corner.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFF0000);
		assertThat(image.getRGB(corner.x() + 4, corner.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFFFFFF);
		assertThat(image.getRGB(corner.x() + BLOCK / 2, corner.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFFFFFF);
		// une case non cachée n'est pas cerclée
		var other = Utils.convertBlockPointToGraphicPoint(new Position(1, 1));
		assertThat(image.getRGB(other.x() + 1, other.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFFFFFF);
	}
}
