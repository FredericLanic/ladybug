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
package com.kycox.game.engine.view.screen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.view.images.GhostHatImages;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.MenuChase;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;

/** La bande de la poursuite : les images du jeu posées là où {@link MenuChase} les place. */
class ChaseStripTest {
	private static final int WIDTH = 15 * GameMainConstants.BLOCK_SIZE;
	private static final int TOP = 100;
	private static final long OUT_PAUSE = 6_500;
	private static final long BACK_START = 7_000;

	private final Graphics2D g2d = mock(Graphics2D.class);
	private final LadybugView ladybug = mock(LadybugView.class);
	private final BufferedImage ladybugImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
	private final ImageObserver observer = (image, flags, x, y, width, height) -> false;
	private final ScreenFrame frame;
	private long now = 1_000_000;
	private final ChaseStrip strip;

	ChaseStripTest() {
		var snapshot = mock(GameSnapshot.class, RETURNS_DEEP_STUBS);
		when(snapshot.maze().nbrBlocksByLine()).thenReturn(15);
		when(snapshot.maze().nbrLines()).thenReturn(15);
		frame = new ScreenFrame(snapshot, observer);
		when(ladybug.getChompingImage(anyInt(), any(), any())).thenReturn(ladybugImage);
		strip = new ChaseStrip(ladybug, new MenuChase(), () -> now);
	}

	private List<Image> drawnImages() {
		var images = ArgumentCaptor.forClass(Image.class);
		verify(g2d, atLeastOnce()).drawImage(images.capture(), anyInt(), anyInt(), eq(observer));
		return images.getAllValues();
	}

	@Test
	void aGhostQueueAndLadybugAreDrawnTogetherFromTheStartOfTheOutwardRun() {
		now += 3_000;

		strip.draw(g2d, frame, TOP);

		var images = drawnImages();
		assertThat(images).hasSize(MenuChase.GHOST_COUNT + 1);
		assertThat(images.getLast()).isSameAs(ladybugImage);
	}

	@Test
	void ladybugFacesRightGoingOutAndLeftComingBack() {
		now += 3_000;
		strip.draw(g2d, frame, TOP);
		now += BACK_START - 3_000 + 1_000;
		strip.draw(g2d, frame, TOP);

		verify(ladybug, atLeastOnce()).getChompingImage(anyInt(), eq(GameMainConstants.POINT_RIGHT),
		        eq(LadybugColor.BLUE));
		verify(ladybug, atLeastOnce()).getChompingImage(anyInt(), eq(GameMainConstants.POINT_LEFT),
		        eq(LadybugColor.BLUE));
	}

	@Test
	void theGhostsAreTheSameOnTheOutwardRunAtEveryTimeButScaredOnTheReturn() {
		now += 3_000;
		strip.draw(g2d, frame, TOP);
		now += 500;
		strip.draw(g2d, frame, TOP);
		now += BACK_START - 3_500 + 1_000;
		strip.draw(g2d, frame, TOP);

		var images = drawnImages();
		var outward = images.subList(0, 5);
		var again = images.subList(5, 10);
		var back = images.subList(10, 15);
		assertThat(again.subList(0, 4)).containsExactlyElementsOf(outward.subList(0, 4));
		assertThat(outward.subList(0, 4)).doesNotHaveDuplicates();
		assertThat(back.subList(0, 4)).doesNotContainAnyElementsOf(outward.subList(0, 4));
	}

	@Test
	void nothingIsDrawnDuringThePause() {
		now += OUT_PAUSE;

		strip.draw(g2d, frame, TOP);

		verify(g2d, never()).drawImage(any(Image.class), anyInt(), anyInt(), any(ImageObserver.class));
	}

	@Test
	void theDrawingIsCutToTheStripAndTheFormerCutIsPutBack() {
		now += 3_000;
		var previous = new Rectangle(0, 0, 5, 5);
		when(g2d.getClip()).thenReturn(previous);

		strip.draw(g2d, frame, TOP);

		var order = inOrder(g2d);
		order.verify(g2d).clipRect(0, TOP, WIDTH, MenuChase.STRIP_HEIGHT);
		order.verify(g2d, atLeastOnce()).drawImage(any(Image.class), anyInt(), anyInt(), any(ImageObserver.class));
		order.verify(g2d).setClip(previous);
	}

	@Test
	void theRunStartsWhenTheStripIsCreatedWhateverTheClockSays() {
		strip.draw(g2d, frame, TOP);

		var xs = ArgumentCaptor.forClass(Integer.class);
		verify(g2d, atLeastOnce()).drawImage(any(Image.class), xs.capture(), anyInt(), eq(observer));
		assertThat(xs.getAllValues()).allSatisfy(x -> assertThat(x + MenuChase.FIGURE_SIZE).isNotPositive());
	}

	@Test
	void everyGhostWearsItsBandanaGoingOutAndComingBack() {
		now += 3_000;
		strip.draw(g2d, frame, TOP);
		now += BACK_START - 3_000 + 1_000;
		strip.draw(g2d, frame, TOP);

		var ghosts = drawnImages().stream().filter(image -> image != ladybugImage).toList();

		assertThat(ghosts).hasSize(2 * MenuChase.GHOST_COUNT)
		        .allSatisfy(ghost -> assertThat(wearsTheBandana(ghost)).isTrue());
	}

	/** Chaque pixel plein du bandana se retrouve tel quel sur le fantôme. */
	private static boolean wearsTheBandana(Image ghost) {
		var bandana = pixelsOf(GhostHatImages.GHOST_HAT.getImage());
		var dressed = pixelsOf(ghost);
		return IntStream.range(0, bandana.length).filter(i -> bandana[i] >>> 24 == 0xFF)
		        .allMatch(i -> dressed[i] == bandana[i]);
	}

	private static int[] pixelsOf(Image image) {
		var width = image.getWidth(null);
		var height = image.getHeight(null);
		var copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		var graphics = copy.createGraphics();
		graphics.drawImage(image, 0, 0, null);
		graphics.dispose();
		return copy.getRGB(0, 0, width, height, null, 0, width);
	}
}
