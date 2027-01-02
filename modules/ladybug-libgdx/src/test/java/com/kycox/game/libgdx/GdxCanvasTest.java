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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kycox.game.libgdx.scene.Label;
import com.kycox.game.libgdx.scene.TextSize;

/** Le pinceau réel, avec de faux objets libGDX : aucune carte graphique. */
class GdxCanvasTest {
	private final SpriteBatch batch = mock(SpriteBatch.class);
	private final ShapeRenderer shapes = mock(ShapeRenderer.class);
	private final BitmapFont font = mock(BitmapFont.class);
	private final BitmapFontData fontData = mock(BitmapFontData.class);
	private final GlyphLayout layout = mock(GlyphLayout.class);
	private final Texture texture = mock(Texture.class);
	private final List<FrameBuffer> buffers = new ArrayList<>();
	private final GdxCanvas canvas = new GdxCanvas(batch, shapes, font, layout,
	        new Images(path -> texture), this::buffer);

	private FrameBuffer buffer(int width, int height) {
		var buffer = mock(FrameBuffer.class);
		when(buffer.getWidth()).thenReturn(width);
		when(buffer.getHeight()).thenReturn(height);
		when(buffer.getColorBufferTexture()).thenReturn(texture);
		buffers.add(buffer);
		return buffer;
	}

	@BeforeAll
	static void loadNatives() {
		GdxNativesLoader.load();
	}

	@Test
	@DisplayName("le fond est dessiné dans une image, réutilisée tant que sa taille convient")
	void theBackgroundIsRecordedInAnImage() {
		var painting = mock(Runnable.class);

		canvas.recordBackground(480, 600, 720, painting);
		canvas.recordBackground(480, 600, 720, painting);

		assertThat(buffers).hasSize(1);
		assertThat(buffers.get(0).getHeight()).isEqualTo(900);
		var order = inOrder(buffers.get(0), painting);
		order.verify(buffers.get(0)).begin();
		order.verify(painting).run();
		order.verify(buffers.get(0)).end();
	}

	@Test
	@DisplayName("sans largeur à l'écran, l'image garde au moins un pixel")
	void anEmptyWindowStillHasAnImage() {
		canvas.recordBackground(480, 600, 0, () -> {
		});

		assertThat(buffers.get(0).getWidth()).isEqualTo(1);
		assertThat(buffers.get(0).getHeight()).isEqualTo(1);
	}

	@Test
	@DisplayName("une autre taille remplace l'image ; elle est recopiée puis libérée")
	void theBackgroundFollowsTheSizeOfTheScreen() {
		canvas.recordBackground(480, 600, 720, () -> {
		});
		canvas.recordBackground(480, 600, 1080, () -> {
		});
		canvas.drawBackground(480, 600);
		canvas.dispose();

		verify(buffers.get(0)).dispose();
		verify(batch).draw(texture, 0, 0, 480, 600);
		verify(buffers.get(1)).dispose();
	}

	@BeforeEach
	void useAFakeGraphicsCard() {
		Gdx.gl = mock(GL20.class);
		when(font.getData()).thenReturn(fontData);
		when(texture.getWidth()).thenReturn(46);
		when(texture.getHeight()).thenReturn(46);
	}

	@AfterEach
	void forgetIt() {
		Gdx.gl = null;
		Gdx.app = null;
		Gdx.graphics = null;
		Gdx.gl20 = null;
		Gdx.files = null;
	}

	@Test
	@DisplayName("la police du jeu se charge avec ses images, et les libère avec elle")
	void theFontOfTheGameIsLoaded() {
		Gdx.app = mock(Application.class);
		Gdx.graphics = mock(Graphics.class);
		Gdx.gl20 = Gdx.gl;
		Gdx.files = mock(Files.class);
		when(Gdx.files.classpath(anyString()))
		        .thenAnswer(call -> new FileHandle("src/main/resources/" + call.getArgument(0)));

		var loaded = GdxCanvas.loadFont();

		assertThat(loaded.getData().hasGlyph('A')).isTrue();
		assertThat(loaded.ownsTexture()).isTrue();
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
	@DisplayName("un texte est centré sur son point, à la taille demandée, par-dessus son ombre noire")
	void aTextIsCentredOverItsShadow() {
		when(font.getCapHeight()).thenReturn(10f);
		layout.width = 90;

		canvas.text(new Label("Vies 3", 50, 60, new TextSize(56, 100), 0x00ff00));

		verify(fontData).setScale(0.5f);
		var order = inOrder(font);
		order.verify(font).setColor(0, 0, 0, 1);
		order.verify(font).draw(batch, "Vies 3", 50 + 56 * 0.05f, 60 + 56 * 0.05f - 5, 0, Align.center, false);
		order.verify(font).setColor(0, 1, 0, 1);
		order.verify(font).draw(batch, "Vies 3", 50, 55, 0, Align.center, false);
	}

	@Test
	@DisplayName("un texte trop long est réduit à sa largeur")
	void aLongTextIsShrunk() {
		layout.width = 400;

		canvas.text(new Label("Touchez ou Entrée pour rejouer", 50, 60, new TextSize(56, 100), 0xffffff));

		verify(fontData).setScale(0.125f);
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
