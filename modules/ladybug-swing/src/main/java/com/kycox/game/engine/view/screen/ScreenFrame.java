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
package com.kycox.game.engine.view.screen;

import java.awt.image.ImageObserver;

import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;

/**
 * Ce qu'un écran reçoit pour se dessiner : la photo du battement, le composant qui suit le chargement des images, et
 * la zone où il dessine. Cette zone est celle du labyrinthe ; un écran sans labyrinthe, comme le menu, reçoit
 * toute la fenêtre ({@link #inWindow}).
 *
 * @param windowWidth  la largeur de la fenêtre en pixels, ou {@link #MAZE_AREA} quand la zone est celle du labyrinthe
 * @param windowHeight la hauteur de la fenêtre en pixels, ou {@link #MAZE_AREA}
 */
public record ScreenFrame(GameSnapshot snapshot, ImageObserver observer, int windowWidth, int windowHeight) {
	/** La zone de dessin est celle du labyrinthe : pas de fenêtre. */
	static final int MAZE_AREA = 0;

	/** Un cadre dont la zone de dessin est celle du labyrinthe. */
	public ScreenFrame(GameSnapshot snapshot, ImageObserver observer) {
		this(snapshot, observer, MAZE_AREA, MAZE_AREA);
	}

	/** Un cadre dont la zone de dessin est toute la fenêtre, pour un écran qui n'a pas besoin du labyrinthe. */
	public static ScreenFrame inWindow(GameSnapshot snapshot, ImageObserver observer, int width, int height) {
		return new ScreenFrame(snapshot, observer, width, height);
	}

	/** Largeur de la zone de dessin en pixels : celle du labyrinthe, ou celle de la fenêtre. */
	public int width() {
		return windowWidth != MAZE_AREA ? windowWidth
		        : snapshot.maze().nbrBlocksByLine() * GameMainConstants.BLOCK_SIZE;
	}

	/** Hauteur de la zone de dessin en pixels : celle du labyrinthe, ou celle de la fenêtre. */
	public int height() {
		return windowHeight != MAZE_AREA ? windowHeight : snapshot.maze().nbrLines() * GameMainConstants.BLOCK_SIZE;
	}

	/** Ordonnée du milieu de la zone de dessin. */
	public int middleY() {
		return height() / 2;
	}
}
