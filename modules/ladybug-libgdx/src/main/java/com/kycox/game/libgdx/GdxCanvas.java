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

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;

/** Le pinceau réel : les formes et les images, que libGDX dessine par lots séparés. */
final class GdxCanvas implements Canvas {
	/** Assez pour les traits fins des murs ; les traits larges en demandent davantage. */
	private static final int FEWEST_ROUND_END_SIDES = 8;
	private static final float FONT_SCALE = 1.4f;

	private final SpriteBatch batch;
	private final ShapeRenderer shapes;
	private final BitmapFont font;
	private final Images images;

	GdxCanvas(SpriteBatch batch, ShapeRenderer shapes, BitmapFont font, Images images) {
		this.batch = batch;
		this.shapes = shapes;
		this.font = font;
		this.images = images;
	}

	/** Le pinceau de la fenêtre ouverte, avec la police fournie par libGDX. */
	static Canvas create() {
		var font = new BitmapFont(true);
		font.getData().setScale(FONT_SCALE);
		return new GdxCanvas(new SpriteBatch(), new ShapeRenderer(), font, new Images());
	}

	@Override
	public void begin(Matrix4 projection) {
		batch.setProjectionMatrix(projection);
		shapes.setProjectionMatrix(projection);
	}

	@Override
	public void line(float x1, float y1, float x2, float y2, float width, int color, float alpha) {
		shapesMode();
		color(color, alpha);
		shapes.rectLine(x1, y1, x2, y2, width);
		var sides = Math.max(FEWEST_ROUND_END_SIDES, (int) width / 3);
		shapes.circle(x1, y1, width / 2, sides);
		shapes.circle(x2, y2, width / 2, sides);
	}

	@Override
	public void disc(float x, float y, float radius, int color) {
		shapesMode();
		color(color, 1);
		shapes.circle(x, y, radius);
	}

	@Override
	public void image(String path, float x, float y, float alpha) {
		imagesMode();
		var region = images.of(path);
		batch.setColor(1, 1, 1, alpha);
		batch.draw(region, x - region.getRegionWidth() / 2f, y - region.getRegionHeight() / 2f);
	}

	@Override
	public void text(String text, float x, float y, int color) {
		imagesMode();
		font.setColor(red(color), green(color), blue(color), 1);
		font.draw(batch, text, x, y - font.getCapHeight() / 2, 0, Align.center, false);
	}

	@Override
	public void end() {
		if (shapes.isDrawing()) {
			shapes.end();
		}
		if (batch.isDrawing()) {
			batch.end();
		}
	}

	@Override
	public void dispose() {
		batch.dispose();
		shapes.dispose();
		font.dispose();
		images.dispose();
	}

	private void shapesMode() {
		if (batch.isDrawing()) {
			batch.end();
		}
		if (!shapes.isDrawing()) {
			// sans le mélange, la transparence des portes serait ignorée
			Gdx.gl.glEnable(GL20.GL_BLEND);
			shapes.begin(ShapeRenderer.ShapeType.Filled);
		}
	}

	private void imagesMode() {
		if (shapes.isDrawing()) {
			shapes.end();
		}
		if (!batch.isDrawing()) {
			batch.begin();
		}
	}

	private void color(int color, float alpha) {
		shapes.setColor(red(color), green(color), blue(color), alpha);
	}

	private static float red(int color) {
		return (color >> 16 & 0xff) / 255f;
	}

	private static float green(int color) {
		return (color >> 8 & 0xff) / 255f;
	}

	private static float blue(int color) {
		return (color & 0xff) / 255f;
	}
}
