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
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.kycox.game.libgdx.scene.Screen;

/** La vue du jeu, à ses proportions et calée en haut de l'écran, sous l'encoche, puis celle des commandes. */
final class TopViewport extends Viewport {
	private float gameWidth = 1;
	private float gameHeight = 1;

	TopViewport(Camera camera) {
		setCamera(camera);
		setWorldSize(gameWidth, gameHeight);
	}

	boolean showsGame(float width, float height) {
		return gameWidth == width && gameHeight == height;
	}

	/** La taille du jeu à montrer ; prise en compte au prochain {@link #update}. */
	void showGame(float width, float height) {
		gameWidth = width;
		gameHeight = height;
	}

	float gameHeight() {
		return gameHeight;
	}

	@Override
	public void update(int screenWidth, int screenHeight, boolean centerCamera) {
		var screen = new Screen(screenWidth, screenHeight, Gdx.graphics.getSafeInsetTop());
		var area = screen.fit(gameWidth, gameHeight);
		setWorldSize(gameWidth, area.worldHeight());
		setScreenBounds(area.x(), area.y(), area.width(), area.height());
		apply(centerCamera);
	}
}
