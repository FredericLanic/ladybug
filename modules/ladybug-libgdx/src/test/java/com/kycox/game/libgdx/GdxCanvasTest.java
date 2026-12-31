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
package com.kycox.game.libgdx;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;

/** Le pinceau réel, avec de faux objets libGDX : aucune carte graphique. */
class GdxCanvasTest {
	private final SpriteBatch batch = mock(SpriteBatch.class);
	private final ShapeRenderer shapes = mock(ShapeRenderer.class);
	private final BitmapFont font = mock(BitmapFont.class);
	private final Texture texture = mock(Texture.class);
	private final GdxCanvas canvas = new GdxCanvas(batch, shapes, font, new Images(path -> texture));

	@BeforeEach
	void useAFakeGraphicsCard() {
		Gdx.gl = mock(GL20.class);
		when(texture.getWidth()).thenReturn(46);
		when(texture.getHeight()).thenReturn(46);
	}

	@AfterEach
	void forgetIt() {
		Gdx.gl = null;
	}

	@Test
	@DisplayName("un trait ouvre le lot des formes, après avoir fermé celui des images")
	void aLineSwitchesToShapes() {
		when(batch.isDrawing()).thenReturn(true);

		canvas.line(0, 0, 10, 0, 4, 0xff0000, 0.5f);

		verify(batch).end();
		verify(shapes).begin(ShapeRenderer.ShapeType.Filled);
		verify(shapes).setColor(1, 0, 0, 0.5f);
		verify(shapes).rectLine(0, 0, 10, 0, 4);
		verify(shapes).circle(10, 0, 2, 8);
	}

	@Test
	@DisplayName("une image est posée par son centre, après avoir fermé les formes")
	void anImageIsCentred() {
		when(shapes.isDrawing()).thenReturn(true);

		canvas.disc(1, 2, 3, 0x0000ff);
		canvas.image("any.png", 100, 100, 0.3f);

		verify(shapes).circle(1, 2, 3);
		verify(shapes).end();
		verify(batch).begin();
		verify(batch).setColor(1, 1, 1, 0.3f);
		verify(batch).draw(any(TextureRegion.class), org.mockito.ArgumentMatchers.eq(77f),
		        org.mockito.ArgumentMatchers.eq(77f));
	}

	@Test
	@DisplayName("un texte est centré sur son point")
	void aTextIsCentred() {
		when(font.getCapHeight()).thenReturn(10f);

		canvas.text("Vies 3", 50, 60, 0x00ff00);

		verify(font).setColor(0, 1, 0, 1);
		verify(font).draw(batch, "Vies 3", 50, 55, 0, Align.center, false);
	}

	@Test
	@DisplayName("fermer termine les lots ouverts, libérer libère tout")
	void endingAndDisposing() {
		var projection = new Matrix4();
		when(shapes.isDrawing()).thenReturn(true);
		when(batch.isDrawing()).thenReturn(true);
		canvas.image("any.png", 0, 0, 1);

		canvas.begin(projection);
		canvas.end();
		canvas.dispose();

		verify(batch).setProjectionMatrix(projection);
		verify(shapes).setProjectionMatrix(projection);
		verify(batch).end();
		verify(batch).dispose();
		verify(shapes).dispose();
		verify(font).dispose();
		verify(texture).dispose();
	}
}
