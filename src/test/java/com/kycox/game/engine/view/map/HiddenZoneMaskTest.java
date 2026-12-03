package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/** Mode debug des zones cachées : un contour rouge autour de chaque case (chemins cachés). */
class HiddenZoneMaskTest {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** Corridor caché de (3,3) à (7,3), comme dans {@code demo/hidden-demo.txt}. */
	private static final Set<Position> HIDDEN = Set.of(new Position(3, 3), new Position(4, 3), new Position(5, 3),
	        new Position(6, 3), new Position(7, 3));

	private static MazeSnapshot maze() {
		return new MazeSnapshot(1, 11, 7, List.of(), List.of(), HIDDEN);
	}

	@Test
	@DisplayName("Mode debug : chaque case cachée est cerclée de rouge sur 1 pixel, le centre n'est pas touché")
	void debugOutlinesAreRedAndOnePixelWide() {
		var image = new BufferedImage(11 * BLOCK, 7 * BLOCK, BufferedImage.TYPE_INT_RGB);
		var g = image.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		new HiddenZoneMask().drawDebugOutlines(g, maze());
		g.dispose();

		var corner = Utils.convertBlockPointToGraphicPoint(new Position(3, 3));
		assertThat(image.getRGB(corner.x(), corner.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFF0000);
		assertThat(image.getRGB(corner.x() + 1, corner.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFFFFFF);
		assertThat(image.getRGB(corner.x() + BLOCK / 2, corner.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFFFFFF);
		// une case non cachée n'est pas cerclée
		var other = Utils.convertBlockPointToGraphicPoint(new Position(1, 1));
		assertThat(image.getRGB(other.x(), other.y() + BLOCK / 2) & 0xFFFFFF).isEqualTo(0xFFFFFF);
	}
}
