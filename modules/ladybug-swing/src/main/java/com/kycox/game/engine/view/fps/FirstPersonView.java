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
package com.kycox.game.engine.view.fps;

import java.awt.Graphics2D;

import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.FollowedCharacter;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Perception;
import com.kycox.game.visibility.VisibilityRule;
import com.kycox.game.presentation.FpsCamera;

/**
 * Prototype FPS : le labyrinthe vu des yeux de Ladybug, avec son plan dans un
 * coin. La caméra est au centre de sa case (la position du snapshot est le coin
 * haut-gauche, en pixels) et regarde dans sa direction.
 */
public final class FirstPersonView {
	private final LocalPreferences preferences;
	private final FpsMinimap minimap;
	/** L'angle dessiné de la caméra, qui tourne en douceur vers le cap. */
	private final FpsCamera camera = new FpsCamera();

	public FirstPersonView(LocalPreferences preferences, FpsMinimap minimap) {
		this.preferences = preferences;
		this.minimap = minimap;
	}

	public void draw(Graphics2D g2d, GameSnapshot snapshot, int width, int height) {
		snapshot.followedCharacter().ifPresent(followed -> drawFrom(g2d, snapshot, followed, width, height));
	}

	private void drawFrom(Graphics2D g2d, GameSnapshot snapshot, FollowedCharacter followed, int width, int height) {
		preferences.followFpsHeading(followed.direction());
		var heading = preferences.getFpsHeading();
		var cameraX = (double) followed.position().x() / GameMainConstants.BLOCK_SIZE + 0.5;
		var cameraY = (double) followed.position().y() / GameMainConstants.BLOCK_SIZE + 0.5;
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		var sprites = FpsSprites.of(snapshot, visibility);
		// la caméra tourne en douceur vers le cap ; les commandes, elles, suivent le cap exact (un quart de tour)
		var angle = camera.follow(StrictMath.atan2(heading.y(), heading.x()), System.nanoTime());
		FpsRenderer.render(g2d, snapshot.maze(), cameraX, cameraY, angle, width, height, sprites);
		minimap.draw(g2d, snapshot, visibility, width);
	}
}
