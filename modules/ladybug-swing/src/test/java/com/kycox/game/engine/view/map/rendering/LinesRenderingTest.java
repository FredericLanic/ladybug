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
package com.kycox.game.engine.view.map.rendering;

import com.kycox.game.engine.view.map.MazeTheme;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.awt.Graphics2D;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.presentation.OutlineFixture;

/**
 * Tests des règles de {@link LinesRendering} (étape 7D), sur des situations
 * simples ; l'ensemble des 8 niveaux est couvert par
 * {@link LinesRenderingGoldenTest}.
 */
class LinesRenderingTest {
	private static final int B = GameMainConstants.BLOCK_SIZE;
	private static final int H = B / 2;
	/** Case du milieu, loin des bords du labyrinthe. */
	private static final int COL = 5;
	private static final int ROW = 5;
	private static final int X = COL * B;
	private static final int Y = ROW * B;

	private final LinesRendering rendering = new LinesRendering(MazeTheme.defaults());
	private final Graphics2D g2d = mock(Graphics2D.class);

	private void draw(OutlineFixture fixture, int column, int row) {
		rendering.displayScreenBlockBorders(g2d, fixture.outline(), column * B, row * B);
	}

	private void assertNoOtherStroke() {
		verify(g2d, never()).drawArc(anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	@DisplayName("une case sans bordure ne dessine rien")
	void emptyBlockDrawsNothing() {
		draw(new OutlineFixture(), COL, ROW);

		verify(g2d, never()).drawLine(anyInt(), anyInt(), anyInt(), anyInt());
		assertNoOtherStroke();
	}

	@Test
	@DisplayName("un mur isolé à gauche dessine le côté gauche entier")
	void isolatedLeftWallDrawsTheLeftSide() {
		draw(new OutlineFixture().with(COL, ROW, "L"), COL, ROW);

		verify(g2d, times(1)).drawLine(X, Y, X, Y + B);
		verify(g2d, times(1)).drawLine(anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	@DisplayName("un mur isolé en haut dessine le côté haut entier")
	void isolatedUpWallDrawsTheUpSide() {
		draw(new OutlineFixture().with(COL, ROW, "U"), COL, ROW);

		verify(g2d, times(1)).drawLine(X, Y, X + B, Y);
		verify(g2d, times(1)).drawLine(anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	@DisplayName("un mur isolé à droite dessine le côté droit entier")
	void isolatedRightWallDrawsTheRightSide() {
		draw(new OutlineFixture().with(COL, ROW, "R"), COL, ROW);

		verify(g2d, times(1)).drawLine(X + B, Y, X + B, Y + B);
		verify(g2d, times(1)).drawLine(anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	@DisplayName("un mur isolé en bas dessine le côté bas entier")
	void isolatedDownWallDrawsTheDownSide() {
		draw(new OutlineFixture().with(COL, ROW, "D"), COL, ROW);

		verify(g2d, times(1)).drawLine(X, Y + B, X + B, Y + B);
		verify(g2d, times(1)).drawLine(anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	@DisplayName("un coin gauche-haut dessine un arc, et aucun côté entier")
	void leftUpCornerDrawsAnArc() {
		draw(new OutlineFixture().with(COL, ROW, "LU"), COL, ROW);

		verify(g2d, times(1)).drawArc(X, Y, B, B, 90, 90);
		verify(g2d, never()).drawLine(anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	@DisplayName("les trois autres coins dessinent chacun leur arc")
	void otherCornersDrawTheirArc() {
		draw(new OutlineFixture().with(COL, ROW, "LD"), COL, ROW);
		verify(g2d, times(1)).drawArc(X, Y, B, B, 270, -90);

		draw(new OutlineFixture().with(COL, ROW, "RU"), COL, ROW);
		verify(g2d, times(1)).drawArc(X, Y, B, B, 0, 90);

		draw(new OutlineFixture().with(COL, ROW, "RD"), COL, ROW);
		verify(g2d, times(1)).drawArc(X, Y, B, B, 270, 90);
	}

	@Test
	@DisplayName("un coin gauche-haut prolonge son côté haut vers la voisine de droite qui a aussi un mur en haut")
	void cornerExtendsTowardsTheEastNeighbour() {
		draw(new OutlineFixture().with(COL, ROW, "LU").with(COL + 1, ROW, "U"), COL, ROW);

		verify(g2d, times(1)).drawLine(X + H, Y, X + B, Y);
	}

	@Test
	@DisplayName("un coin gauche-haut ne prolonge rien si la voisine de droite n'a pas de mur en haut")
	void cornerDoesNotExtendWithoutAWall() {
		draw(new OutlineFixture().with(COL, ROW, "LU"), COL, ROW);

		verify(g2d, never()).drawLine(X + H, Y, X + B, Y);
	}

	@Test
	@DisplayName("un côté haut se prolonge vers la voisine en haut à droite qui a un mur à gauche")
	void upSideExtendsTowardsTheDiagonalNeighbour() {
		draw(new OutlineFixture().with(COL, ROW, "U").with(COL + 1, ROW - 1, "L"), COL, ROW);

		verify(g2d, times(1)).drawLine(X + H, Y, X + B, Y);
	}

	@Test
	@DisplayName("un coin droite-haut prolonge son côté haut vers la voisine de gauche")
	void cornerExtendsTowardsTheWestNeighbour() {
		draw(new OutlineFixture().with(COL, ROW, "RU").with(COL - 1, ROW, "U"), COL, ROW);

		verify(g2d, times(1)).drawLine(X, Y, X + H, Y);
	}

	@Test
	@DisplayName("un coin gauche-haut prolonge son côté gauche vers la voisine du dessous")
	void cornerExtendsTowardsTheSouthNeighbour() {
		draw(new OutlineFixture().with(COL, ROW, "LU").with(COL, ROW + 1, "L"), COL, ROW);

		verify(g2d, times(1)).drawLine(X, Y + H, X, Y + B);
	}

	@Test
	@DisplayName("un coin droite-bas prolonge son côté droit vers la voisine du dessus")
	void cornerExtendsTowardsTheNorthNeighbour() {
		draw(new OutlineFixture().with(COL, ROW, "RD").with(COL, ROW - 1, "R"), COL, ROW);

		verify(g2d, times(1)).drawLine(X + B, Y, X + B, Y + H);
	}

	@Test
	@DisplayName("le bord gauche du labyrinthe (hors coins) dessine un côté gauche entier")
	void leftEdgeDrawsAFullSide() {
		draw(new OutlineFixture(), 0, ROW);

		verify(g2d, times(1)).drawLine(0, Y, 0, Y + B);
	}

	@Test
	@DisplayName("le coin haut-gauche du labyrinthe dessine un arc et deux demi-côtés")
	void labyrinthTopLeftCorner() {
		draw(new OutlineFixture(), 0, 0);

		verify(g2d, times(1)).drawArc(0, 0, B, B, 90, 90);
		verify(g2d, times(1)).drawLine(0, H, 0, B);
		verify(g2d, times(1)).drawLine(H, 0, B, 0);
	}

	@Test
	@DisplayName("le coin bas-droit du labyrinthe dessine un arc et deux demi-côtés")
	void labyrinthBottomRightCorner() {
		var x = 14 * B;
		draw(new OutlineFixture(), 14, 14);

		verify(g2d, times(1)).drawArc(x, x, B, B, 270, 90);
		verify(g2d, times(1)).drawLine(x + B, x, x + B, x + H);
		verify(g2d, times(1)).drawLine(x, x + B, x + H, x + B);
	}
}
