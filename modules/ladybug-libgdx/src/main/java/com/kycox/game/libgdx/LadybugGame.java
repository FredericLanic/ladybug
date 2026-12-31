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

import java.util.function.Supplier;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.kycox.game.libgdx.scene.GameSession;
import com.kycox.game.libgdx.scene.Scene;

/** Le jeu vu par libGDX : à chaque image, lire les touches, faire battre la partie et la dessiner. */
public final class LadybugGame extends ApplicationAdapter {
	private final GameSession session;
	private final ScreenKeeper screenKeeper;
	private final Supplier<Canvas> canvasFactory;
	private final ArrowKeys arrows = new ArrowKeys();

	private Canvas canvas;
	private ScenePainter painter;
	private Viewport viewport;
	private boolean screenKeptOn;

	/** @param session la partie à jouer dans la fenêtre du PC */
	public LadybugGame(GameSession session) {
		this(session, ScreenKeeper.none());
	}

	/**
	 * @param session      la partie à jouer
	 * @param screenKeeper garde l'écran allumé pendant la partie
	 */
	public LadybugGame(GameSession session, ScreenKeeper screenKeeper) {
		this(session, screenKeeper, GdxCanvas::create);
	}

	LadybugGame(GameSession session, ScreenKeeper screenKeeper, Supplier<Canvas> canvasFactory) {
		this.session = session;
		this.screenKeeper = screenKeeper;
		this.canvasFactory = canvasFactory;
	}

	@Override
	public void create() {
		canvas = canvasFactory.get();
		painter = new ScenePainter(canvas);
		var camera = new OrthographicCamera();
		// l'axe vertical vers le bas, comme le jeu
		camera.setToOrtho(true);
		viewport = new TopViewport(camera);
	}

	@Override
	public void render() {
		readKeys();
		session.update();
		keepScreenOnWhilePlaying();
		var scene = session.scene();
		fit(scene);
		ScreenUtils.clear(0, 0, 0, 1);
		viewport.apply();
		canvas.begin(viewport.getCamera().combined);
		painter.paint(scene);
		canvas.end();
	}

	@Override
	public void resize(int width, int height) {
		viewport.update(width, height, true);
	}

	@Override
	public void dispose() {
		canvas.dispose();
	}

	private void readKeys() {
		arrows.direction().ifPresent(session::turn);
		if (Gdx.input.isKeyJustPressed(Keys.ENTER)) {
			session.restart();
		}
		if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
			Gdx.app.exit();
		}
	}

	/** Ne prévient l'écran qu'au début et à la fin d'une partie. */
	private void keepScreenOnWhilePlaying() {
		var playing = session.isPlaying();
		if (playing == screenKeptOn) {
			return;
		}
		screenKeptOn = playing;
		if (playing) {
			screenKeeper.keepOn();
		} else {
			screenKeeper.release();
		}
	}

	/** Suit la taille du labyrinthe, bandeau compris. */
	private void fit(Scene scene) {
		if (viewport.getWorldWidth() != scene.width() || viewport.getWorldHeight() != scene.totalHeight()) {
			viewport.setWorldSize(scene.width(), scene.totalHeight());
			viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
		}
	}
}
