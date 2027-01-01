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
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kycox.game.libgdx.scene.IntroFrames;

class GdxIntroPainterTest {
	private final ShapeRenderer shapes = mock(ShapeRenderer.class);
	private final SpriteBatch batch = mock(SpriteBatch.class);
	private final Texture texture = mock(Texture.class);
	private final GdxIntroPainter painter = new GdxIntroPainter(shapes, batch, new Images(path -> texture));

	@BeforeAll
	static void loadNatives() {
		GdxNativesLoader.load();
	}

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
	@DisplayName("Les formes passent par le pochoir ; sans Ladybug ni noir, rien d'autre")
	void shapesAreStencilled() {
		painter.paint(IntroFrames.at(0), 720, 1600);

		verify(Gdx.gl, atLeastOnce()).glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_INVERT);
		verify(Gdx.gl).glDisable(GL20.GL_STENCIL_TEST);
		verify(batch, never()).draw(any(TextureRegion.class), anyFloat(), anyFloat(), anyFloat(), anyFloat());
	}

	@Test
	@DisplayName("Avec Ladybug et la traînée : des traits, son image, et le voile noir à la fin")
	void theWholeSceneIsPainted() {
		painter.paint(IntroFrames.at(3000), 720, 1600);
		painter.paint(IntroFrames.at(6800), 720, 1600);
		painter.dispose();

		verify(shapes, atLeastOnce()).rectLine(anyFloat(), anyFloat(), anyFloat(), anyFloat(), anyFloat());
		verify(batch, atLeastOnce()).draw(any(TextureRegion.class), anyFloat(), anyFloat(), anyFloat(), anyFloat());
		verify(shapes, atLeastOnce()).setColor(org.mockito.ArgumentMatchers.eq(0f), org.mockito.ArgumentMatchers.eq(0f),
		        org.mockito.ArgumentMatchers.eq(0f), org.mockito.ArgumentMatchers.floatThat(alpha -> alpha > 0.5f));
		verify(shapes).dispose();
		verify(batch).dispose();
		assertThat(Gdx.gl).isNotNull();
	}
}
