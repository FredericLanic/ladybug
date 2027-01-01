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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.presentation.intro.IntroTimeline;
import com.kycox.game.presentation.intro.LadybugPose;
import com.kycox.game.presentation.intro.LadybugRun;

/** Dessine l'intro du studio à un instant donné, à la taille de la fenêtre. */
final class IntroScene {
	/** La partie du dessin toujours visible, en unités du logo, et son centre. */
	private static final double STAGE_WIDTH = 1000;
	private static final double STAGE_HEIGHT = 735;
	private static final double CENTER_X = 512;
	private static final double CENTER_Y = 523;

	/** De combien Ladybug s'élargit et se tasse en retombant. */
	private static final double FLATTENING = 0.25;
	/** Le liseré blanc autour de Ladybug : bleu foncé, elle se perdrait sur le noir du K. */
	private static final double HALO = 3;
	/** Celui du menu, qui suit l'intro. */
	private static final LadybugColor LADYBUG_COLOR = LadybugColor.BLUE;

	private final LadybugView ladybug;

	IntroScene(LadybugView ladybug) {
		this.ladybug = ladybug;
	}

	void draw(Graphics2D g2d, long time, int width, int height) {
		g2d.setColor(Color.WHITE);
		g2d.fillRect(0, 0, width, height);
		drawStage((Graphics2D) g2d.create(), time, width, height);
		darken(g2d, IntroTimeline.darkness(time), width, height);
	}

	private static void darken(Graphics2D g2d, double darkness, int width, int height) {
		// un voile invisible coûterait autant à dessiner qu'un vrai, à chaque image
		if (darkness > 0) {
			g2d.setColor(new Color(0f, 0f, 0f, (float) darkness));
			g2d.fillRect(0, 0, width, height);
		}
	}

	private void drawStage(Graphics2D stage, long time, int width, int height) {
		stage.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		stage.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		stage.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		stage.transform(fittingIn(width, height));
		BlueTrail.draw(stage, LadybugRun.distanceInLogo(time));
		StudioLogo.draw(stage, time);
		LadybugRun.poseAt(time).ifPresent(pose -> drawLadybug(stage, pose));
		stage.dispose();
	}

	private static AffineTransform fittingIn(int width, int height) {
		var scale = Math.min(width / STAGE_WIDTH, height / STAGE_HEIGHT);
		var transform = AffineTransform.getTranslateInstance(width / 2.0, height / 2.0);
		transform.scale(scale, scale);
		transform.translate(-CENTER_X, -CENTER_Y);
		return transform;
	}

	private void drawLadybug(Graphics2D stage, LadybugPose pose) {
		var image = ladybug.getChompingImage(pose.mouthFrame(), pose.heading(), LADYBUG_COLOR);
		var width = 2 * pose.radius() * (1 + FLATTENING * pose.flattening());
		var height = 2 * pose.radius() * (1 - FLATTENING * pose.flattening());
		var placing = AffineTransform.getTranslateInstance(pose.x() - width / 2, pose.y() - height / 2);
		stage.setColor(Color.WHITE);
		stage.fill(new Ellipse2D.Double(pose.x() - width / 2 - HALO, pose.y() - height / 2 - HALO, width + 2 * HALO,
		        height + 2 * HALO));
		placing.scale(width / image.getWidth(null), height / image.getHeight(null));
		stage.drawImage(image, placing, null);
	}
}
