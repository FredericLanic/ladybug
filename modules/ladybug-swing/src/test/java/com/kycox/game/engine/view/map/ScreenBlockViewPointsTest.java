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
package com.kycox.game.engine.view.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.view.images.FruitImages;
import com.kycox.game.engine.view.images.PointSprites;
import com.kycox.game.engine.view.map.rendering.DisplayRendering;
import com.kycox.game.engine.view.map.rendering.LinesRendering;
import com.kycox.game.engine.view.map.rendering.TilesRendering492;
import com.kycox.game.engine.view.map.rendering.TilesRendering584;
import com.kycox.game.engine.view.map.rendering.TilesRenderingRedLines;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Gommes, mégagomme et point de régénération : billes brillantes avec {@code sprites.volume},
 * anciennes pièces et disque plat sans lui.
 */
class ScreenBlockViewPointsTest {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	private static final int CENTER = SIZE / 2;

	private static ScreenBlockView view(boolean volume) {
		var view = new ScreenBlockView(mock(FruitImages.class),
		        new DisplayRendering(new MazeOutline(), new LinesRendering(MazeTheme.defaults()),
		                new TilesRendering492(), new TilesRendering584(), new TilesRenderingRedLines()),
		        MazeTheme.defaults(), mock(MazeWallsImage.class));
		var properties = mock(GameProperties.class);
		when(properties.hasSpritesVolume()).thenReturn(volume);
		ReflectionTestUtils.setField(view, "gameProperties", properties);
		return view;
	}

	/** Dessine une case isolée portant la gomme, la mégagomme ou le point de régénération demandé. */
	private static BufferedImage draw(ScreenBlockView view, boolean point, boolean megaPoint, boolean reviver) {
		var cell = new CellSnapshot(new Position(0, 0), false, false, false, false, false, point, megaPoint, reviver,
		        false, GameMainConstants.NOFRUITID);
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
		var g2d = image.createGraphics();
		view.display(g2d, new MazeSnapshot(1, 1, 1, List.of(cell)), LevelRendering.TILES_RENDERING_492, 0, 0, false);
		g2d.dispose();
		return image;
	}

	/** Pixel de l'image de la bille, centrée dans la case, qui tombe en (x, y) de la case. */
	private static int spritePixel(BufferedImage sprite, int x, int y) {
		return sprite.getRGB(x - (SIZE - sprite.getWidth()) / 2, y - (SIZE - sprite.getHeight()) / 2);
	}

	@Test
	@DisplayName("avec le volume, la gomme est la bille de PointSprites, centrée dans la case")
	void gumIsABead() {
		var image = draw(view(true), true, false, false);

		assertThat(image.getRGB(CENTER, CENTER)).isEqualTo(spritePixel(PointSprites.gum(), CENTER, CENTER));
	}

	@Test
	@DisplayName("sans le volume, la gomme garde son ancienne pièce")
	void gumKeepsItsCoinWithoutVolume() {
		var flat = draw(view(false), true, false, false);
		var bead = draw(view(true), true, false, false);

		assertThat(flat.getRGB(CENTER, CENTER)).isNotEqualTo(bead.getRGB(CENTER, CENTER));
		// la pièce est bien dessinée : un pixel au moins n'est plus transparent sur sa ligne centrale
		var drawn = false;
		for (var x = CENTER - 7; x <= CENTER + 7; x++) {
			drawn |= (flat.getRGB(x, CENTER) >>> 24) > 0;
		}
		assertThat(drawn).isTrue();
	}

	@Test
	@DisplayName("avec le volume, la mégagomme est dessinée en bille et dépasse la gomme")
	void megaGumIsABeadBiggerThanTheGum() {
		var mega = draw(view(true), true, true, false);
		var gum = draw(view(true), true, false, false);

		assertThat(mega.getRGB(CENTER, CENTER) >>> 24).isEqualTo(255);
		// 8 px du centre : dans la mégagomme (rayon 7 à 9), hors de la gomme (rayon 5,5)
		assertThat(mega.getRGB(CENTER - 6, CENTER - 6) >>> 24).isGreaterThan(gum.getRGB(CENTER - 6, CENTER - 6) >>> 24);
	}

	@Test
	@DisplayName("avec le volume, le point de régénération est une sphère à la couleur du thème")
	void reviverIsASphere() {
		var image = draw(view(true), false, false, true);

		assertThat(image.getRGB(CENTER, CENTER))
		        .isEqualTo(spritePixel(PointSprites.reviver(MazeTheme.defaults().ghostReviver()), CENTER, CENTER));
	}

	@Test
	@DisplayName("sans le volume, le point de régénération reste un disque plat de la couleur du thème")
	void reviverIsAFlatDiscWithoutVolume() {
		var image = draw(view(false), false, false, true);

		assertThat(image.getRGB(CENTER, CENTER)).isEqualTo(MazeTheme.defaults().ghostReviver().getRGB());
	}
}
