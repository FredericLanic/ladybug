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
package com.kycox.game.libgdx.scene;

import java.util.List;
import java.util.Optional;

import com.kycox.game.presentation.intro.LogoPoint;

/**
 * Tout ce qu'il y a à peindre de l'intro à un instant, en unités du logo, du fond vers le devant.
 *
 * @param clip     les contours hors desquels le bleu ne se voit pas
 * @param trail    les débuts de chemins bleus
 * @param shapes   les formes pleines du logo et du nom
 * @param ladybug  absente tant qu'elle n'est pas entrée en scène
 * @param darkness le noir qui couvre l'image, de 0 à 1
 */
public record IntroFrame(List<List<LogoPoint>> clip, List<Trail> trail, List<Shape> shapes, Optional<Ball> ladybug,
        float darkness) {

	/** Une ligne brisée épaisse, couleur 0xRRVVBB. */
	public record Trail(List<LogoPoint> points, float width, int color) {
	}

	/** Des contours remplis d'une couleur ; un contour dans un autre y fait un trou. */
	public record Shape(List<List<LogoPoint>> contours, int color) {
	}

	/** Ladybug : son image, étirée à cette taille autour de son centre. */
	public record Ball(String picture, float x, float y, float width, float height) {
	}
}
