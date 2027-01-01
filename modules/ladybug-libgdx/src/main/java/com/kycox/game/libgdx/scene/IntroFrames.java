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

import static com.kycox.game.presentation.intro.IntroTimeline.bladeSize;
import static com.kycox.game.presentation.intro.IntroTimeline.darkness;
import static com.kycox.game.presentation.intro.IntroTimeline.halvesGap;
import static com.kycox.game.presentation.intro.IntroTimeline.wordsGap;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.presentation.intro.IntroTimeline;
import com.kycox.game.presentation.intro.LadybugPose;
import com.kycox.game.presentation.intro.LadybugRun;
import com.kycox.game.presentation.intro.LogoLetter;
import com.kycox.game.presentation.intro.LogoPoint;
import com.kycox.game.presentation.intro.Outline;
import com.kycox.game.presentation.intro.StudioOutlines;
import com.kycox.game.presentation.intro.TrailPlan;

/** Compose l'image de l'intro du studio à un instant donné. */
public final class IntroFrames {
	/** De combien Ladybug s'élargit et se tasse en retombant, comme au bureau. */
	private static final float FLATTENING = 0.25f;
	private static final LadybugColor LADYBUG_COLOR = LadybugColor.BLUE;

	private IntroFrames() {
	}

	public static boolean isOver(long millis) {
		return IntroTimeline.isOver(millis);
	}

	/** @param millis le temps écoulé depuis le début de l'intro */
	public static IntroFrame at(long millis) {
		var trail = TrailPlan.at(LadybugRun.distanceInLogo(millis)).stream()
		        .map(stroke -> new IntroFrame.Trail(stroke.path().beginning(stroke.length()), TrailPlan.WIDTH,
		                stroke.color()))
		        .toList();
		return new IntroFrame(TrailPlan.INSIDE_THE_LOGO.polylines(), trail, shapes(millis),
		        LadybugRun.poseAt(millis).map(IntroFrames::ball), (float) darkness(millis));
	}

	private static List<IntroFrame.Shape> shapes(long millis) {
		var gap = halvesGap(millis);
		var shapes = new ArrayList<IntroFrame.Shape>();
		shapes.add(shape(StudioOutlines.LEFT_HALF, shifted(-gap)));
		shapes.add(shape(StudioOutlines.RIGHT_HALF, shifted(gap)));
		var size = bladeSize(millis);
		if (size > 0) {
			shapes.add(shape(StudioOutlines.BLADE, growing(size)));
		}
		for (var letter : LogoLetter.values()) {
			shapes.add(letter(letter, millis));
		}
		return shapes;
	}

	private static IntroFrame.Shape letter(LogoLetter letter, long millis) {
		var weight = LadybugRun.pressAt(millis).filter(press -> press.letter() == letter)
		        .map(LadybugRun.Press::weight).orElse(0.0);
		var press = letter.pressedBy(weight);
		var gap = wordsGap(millis);
		var dx = letter.side() == LogoLetter.Side.LEFT ? -gap : gap;
		return shape(letter.outline(), point -> new LogoPoint(point.x() + dx, press.apply(point.y())));
	}

	private static IntroFrame.Shape shape(Outline outline, UnaryOperator<LogoPoint> placing) {
		var contours = outline.polylines().stream().map(contour -> contour.stream().map(placing).toList()).toList();
		return new IntroFrame.Shape(contours, StudioOutlines.INK);
	}

	private static UnaryOperator<LogoPoint> shifted(double dx) {
		return point -> new LogoPoint(point.x() + dx, point.y());
	}

	/** La pièce centrale fait un demi-tour en grandissant. */
	private static UnaryOperator<LogoPoint> growing(double size) {
		var angle = -Math.PI * (1 - size);
		var cos = Math.cos(angle) * size;
		var sin = Math.sin(angle) * size;
		return point -> {
			var x = point.x() - StudioOutlines.BLADE_PIVOT_X;
			var y = point.y() - StudioOutlines.BLADE_PIVOT_Y;
			return new LogoPoint(StudioOutlines.BLADE_PIVOT_X + x * cos - y * sin,
			        StudioOutlines.BLADE_PIVOT_Y + x * sin + y * cos);
		};
	}

	private static IntroFrame.Ball ball(LadybugPose pose) {
		var picture = ImagePaths.ladybug(LADYBUG_COLOR, Poses.MOUTH.get(pose.mouthFrame()), pose.heading());
		var diameter = (float) (2 * pose.radius());
		var flattening = FLATTENING * (float) pose.flattening();
		return new IntroFrame.Ball(picture, (float) pose.x(), (float) pose.y(), diameter * (1 + flattening),
		        diameter * (1 - flattening));
	}
}
