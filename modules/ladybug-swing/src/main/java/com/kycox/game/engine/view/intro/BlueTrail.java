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
package com.kycox.game.engine.view.intro;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;

import com.kycox.game.presentation.intro.TrailPlan;

/** Peint la traînée bleue que {@link TrailPlan} calcule. */
final class BlueTrail {
	private static final Shape INSIDE_THE_LOGO = AwtShapes.of(TrailPlan.INSIDE_THE_LOGO);

	private BlueTrail() {
	}

	/** @param distance le chemin déjà parcouru par Ladybug dans le logo */
	static void draw(Graphics2D g2d, double distance) {
		var previousClip = g2d.getClip();
		g2d.clip(INSIDE_THE_LOGO);
		TrailPlan.at(distance).forEach(stroke -> drawBeginning(g2d, stroke));
		g2d.setClip(previousClip);
	}

	/** Trace le début du chemin : un seul tiret, suivi d'un vide plus long que le chemin. */
	private static void drawBeginning(Graphics2D g2d, TrailPlan.Stroke stroke) {
		var oneDash = new float[] { (float) stroke.length(), (float) stroke.path().length() + TrailPlan.WIDTH };
		g2d.setColor(new Color(stroke.color()));
		g2d.setStroke(
		        new BasicStroke(TrailPlan.WIDTH, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, oneDash, 0));
		g2d.draw(AwtShapes.of(stroke.path().outline()));
	}
}
