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

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.kycox.game.libgdx.scene.IntroFrame;
import com.kycox.game.presentation.intro.LogoPoint;

/**
 * Peint l'intro avec le pochoir (stencil) : libGDX ne remplit ni les formes creuses ni les trous. Chaque contour
 * y est posé en éventail, en inversant les pixels : ceux couverts un nombre impair de fois sont à l'intérieur.
 */
final class GdxIntroPainter implements IntroPainter {
	/** La partie du dessin toujours visible, en unités du logo, et son centre : comme au bureau. */
	private static final float STAGE_WIDTH = 1000;
	private static final float STAGE_HEIGHT = 735;
	private static final float CENTER_X = 512;
	private static final float CENTER_Y = 523;
	/** Assez grand pour couvrir tout écran. */
	private static final float EVERYWHERE = 20_000;
	/** Le liseré blanc autour de Ladybug : bleu foncé, elle se perdrait sur le noir du K. */
	private static final float HALO = 3;

	private final ShapeRenderer shapes;
	private final SpriteBatch batch;
	private final Images images;

	GdxIntroPainter(ShapeRenderer shapes, SpriteBatch batch, Images images) {
		this.shapes = shapes;
		this.batch = batch;
		this.images = images;
	}

	static IntroPainter create() {
		return new GdxIntroPainter(new ShapeRenderer(), new SpriteBatch(), new Images());
	}

	@Override
	public void paint(IntroFrame frame, int width, int height) {
		var camera = cameraFor(width, height);
		shapes.setProjectionMatrix(camera.combined);
		batch.setProjectionMatrix(camera.combined);
		ScreenUtils.clear(1, 1, 1, 1);
		Gdx.gl.glEnable(GL20.GL_STENCIL_TEST);
		cutOut(frame.clip());
		frame.trail().forEach(this::paint);
		frame.shapes().forEach(this::paint);
		Gdx.gl.glDisable(GL20.GL_STENCIL_TEST);
		frame.ladybug().ifPresent(this::paint);
		darken(frame.darkness());
	}

	@Override
	public void dispose() {
		shapes.dispose();
		batch.dispose();
		images.dispose();
	}

	private static OrthographicCamera cameraFor(int width, int height) {
		var scale = Math.min(width / STAGE_WIDTH, height / STAGE_HEIGHT);
		var camera = new OrthographicCamera();
		camera.setToOrtho(true, width / scale, height / scale);
		camera.position.set(CENTER_X, CENTER_Y, 0);
		camera.update();
		return camera;
	}

	/** Note dans le pochoir l'intérieur de ces contours ; ce qui se peint ensuite y reste. */
	private void cutOut(List<List<LogoPoint>> contours) {
		Gdx.gl.glClear(GL20.GL_STENCIL_BUFFER_BIT);
		Gdx.gl.glColorMask(false, false, false, false);
		Gdx.gl.glStencilFunc(GL20.GL_ALWAYS, 0, 1);
		Gdx.gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_INVERT);
		shapes.begin(ShapeRenderer.ShapeType.Filled);
		for (var contour : contours) {
			fan(contour);
		}
		shapes.end();
		Gdx.gl.glColorMask(true, true, true, true);
		Gdx.gl.glStencilFunc(GL20.GL_NOTEQUAL, 0, 1);
		Gdx.gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_KEEP);
	}

	private void fan(List<LogoPoint> contour) {
		var first = contour.get(0);
		for (var i = 1; i + 1 < contour.size(); i++) {
			var here = contour.get(i);
			var next = contour.get(i + 1);
			shapes.triangle((float) first.x(), (float) first.y(), (float) here.x(), (float) here.y(), (float) next.x(),
			        (float) next.y());
		}
	}

	private void paint(IntroFrame.Trail trail) {
		shapes.begin(ShapeRenderer.ShapeType.Filled);
		color(trail.color(), 1);
		var points = trail.points();
		for (var i = 1; i < points.size(); i++) {
			var from = points.get(i - 1);
			var to = points.get(i);
			shapes.rectLine((float) from.x(), (float) from.y(), (float) to.x(), (float) to.y(), trail.width());
			// un disque à chaque angle intérieur arrondit les virages
			if (i + 1 < points.size()) {
				shapes.circle((float) to.x(), (float) to.y(), trail.width() / 2);
			}
		}
		shapes.end();
	}

	private void paint(IntroFrame.Shape shape) {
		cutOut(shape.contours());
		shapes.begin(ShapeRenderer.ShapeType.Filled);
		color(shape.color(), 1);
		everywhere();
		shapes.end();
	}

	private void paint(IntroFrame.Ball ball) {
		shapes.begin(ShapeRenderer.ShapeType.Filled);
		shapes.setColor(1, 1, 1, 1);
		shapes.ellipse(ball.x() - ball.width() / 2 - HALO, ball.y() - ball.height() / 2 - HALO,
		        ball.width() + 2 * HALO, ball.height() + 2 * HALO);
		shapes.end();
		batch.begin();
		batch.draw(images.of(ball.picture()), ball.x() - ball.width() / 2, ball.y() - ball.height() / 2, ball.width(),
		        ball.height());
		batch.end();
	}

	private void darken(float darkness) {
		if (darkness <= 0) {
			return;
		}
		Gdx.gl.glEnable(GL20.GL_BLEND);
		shapes.begin(ShapeRenderer.ShapeType.Filled);
		shapes.setColor(0, 0, 0, darkness);
		everywhere();
		shapes.end();
	}

	private void everywhere() {
		shapes.rect(-EVERYWHERE / 2, -EVERYWHERE / 2, EVERYWHERE, EVERYWHERE);
	}

	private void color(int color, float alpha) {
		shapes.setColor((color >> 16 & 0xff) / 255f, (color >> 8 & 0xff) / 255f, (color & 0xff) / 255f, alpha);
	}
}
