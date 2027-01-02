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

import java.util.function.BiFunction;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.kycox.game.libgdx.scene.Label;

/** Le pinceau réel : les formes et les images, que libGDX dessine par lots séparés. */
final class GdxCanvas implements Canvas {
	/** Assez pour les traits fins des murs ; les traits larges en demandent davantage. */
	private static final int FEWEST_ROUND_END_SIDES = 8;
	/** La police dessinée par {@code doc/police/GeneratePolice.java}, et le cadratin auquel elle l'est. */
	private static final String FONT_PATH = "fonts/ladybug-bold";
	private static final float FONT_EM = 112;
	/** Le décalage de l'ombre noire, en part du cadratin. */
	private static final float SHADOW_SHARE = 0.05f;

	private final SpriteBatch batch;
	private final ShapeRenderer shapes;
	private final BitmapFont font;
	private final GlyphLayout layout;
	private final Images images;
	private final BiFunction<Integer, Integer, FrameBuffer> buffers;
	private FrameBuffer background;

	GdxCanvas(SpriteBatch batch, ShapeRenderer shapes, BitmapFont font, GlyphLayout layout, Images images,
	        BiFunction<Integer, Integer, FrameBuffer> buffers) {
		this.batch = batch;
		this.shapes = shapes;
		this.font = font;
		this.layout = layout;
		this.images = images;
		this.buffers = buffers;
	}

	/** Le pinceau de la fenêtre ouverte. */
	static Canvas create() {
		return new GdxCanvas(new SpriteBatch(), new ShapeRenderer(), loadFont(), new GlyphLayout(), new Images(),
		        (width, height) -> new FrameBuffer(Pixmap.Format.RGB888, width, height, false));
	}

	/** Les images réduites de la police évitent le crénelage des petits textes. */
	private static BitmapFont loadFont() {
		var texture = new Texture(Gdx.files.classpath(FONT_PATH + ".png"), true);
		texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		var font = new BitmapFont(Gdx.files.classpath(FONT_PATH + ".fnt"), new TextureRegion(texture), true);
		font.setOwnsTexture(true);
		font.setUseIntegerPositions(false);
		return font;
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
	public void text(Label label) {
		imagesMode();
		fitFont(label);
		var shadow = label.size().em() * SHADOW_SHARE;
		font.setColor(0, 0, 0, 1);
		write(label, shadow, shadow);
		font.setColor(red(label.color()), green(label.color()), blue(label.color()), 1);
		write(label, 0, 0);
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
	public void recordBackground(float width, float height, int pixelWidth, Runnable painting) {
		// une fenêtre réduite peut n'avoir aucune largeur, et une image vide est refusée
		resizeBackground(Math.max(1, pixelWidth), Math.max(1, Math.round(pixelWidth * height / width)));
		var camera = new OrthographicCamera();
		camera.setToOrtho(true, width, height);
		background.begin();
		ScreenUtils.clear(0, 0, 0, 1);
		begin(camera.combined);
		painting.run();
		end();
		background.end();
	}

	@Override
	public void drawBackground(float width, float height) {
		imagesMode();
		batch.setColor(1, 1, 1, 1);
		batch.draw(background.getColorBufferTexture(), 0, 0, width, height);
	}

	@Override
	public void dispose() {
		disposeBackground();
		batch.dispose();
		shapes.dispose();
		font.dispose();
		images.dispose();
	}

	/** La taille demandée, réduite si le texte dépasse sa largeur. */
	private void fitFont(Label label) {
		var scale = label.size().em() / FONT_EM;
		font.getData().setScale(scale);
		layout.setText(font, label.text());
		if (layout.width > label.size().maxWidth()) {
			font.getData().setScale(scale * label.size().maxWidth() / layout.width);
		}
	}

	private void write(Label label, float dx, float dy) {
		font.draw(batch, label.text(), label.x() + dx, label.y() + dy - font.getCapHeight() / 2, 0, Align.center,
		        false);
	}

	/** Garde la même image tant que sa taille convient. */
	private void resizeBackground(int width, int height) {
		if (background != null && background.getWidth() == width && background.getHeight() == height) {
			return;
		}
		disposeBackground();
		background = buffers.apply(width, height);
	}

	private void disposeBackground() {
		if (background != null) {
			background.dispose();
		}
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
