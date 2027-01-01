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

import static com.kycox.game.presentation.intro.IntroTimeline.bladeSize;
import static com.kycox.game.presentation.intro.IntroTimeline.halvesGap;
import static com.kycox.game.presentation.intro.IntroTimeline.wordsGap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;

import com.kycox.game.presentation.intro.LadybugRun;
import com.kycox.game.presentation.intro.LogoLetter;
import com.kycox.game.presentation.intro.LogoLetter.Side;
import com.kycox.game.presentation.intro.StudioOutlines;

/** Le logo du studio C'hoari Kylo : le C, le K, la pièce centrale qui les relie et le nom dessous. */
final class StudioLogo {
	static final Color INK = new Color(StudioOutlines.INK);

	private static final Shape LEFT_HALF = AwtShapes.of(StudioOutlines.LEFT_HALF);
	private static final Shape BLADE = AwtShapes.of(StudioOutlines.BLADE);
	private static final Shape RIGHT_HALF = AwtShapes.of(StudioOutlines.RIGHT_HALF);

	private StudioLogo() {
	}

	static void draw(Graphics2D g2d, long time) {
		g2d.setColor(INK);
		var gap = halvesGap(time);
		g2d.fill(shifted(LEFT_HALF, -gap));
		g2d.fill(shifted(RIGHT_HALF, gap));
		g2d.fill(growing(bladeSize(time)).createTransformedShape(BLADE));
		drawLetters(g2d, time);
	}

	private static void drawLetters(Graphics2D g2d, long time) {
		var gap = wordsGap(time);
		var press = LadybugRun.pressAt(time);
		for (var letter : LogoLetter.values()) {
			var weight = press.filter(pressed -> pressed.letter() == letter).map(LadybugRun.Press::weight).orElse(0.0);
			g2d.fill(shifted(AwtShapes.pressed(letter, weight), letter.side() == Side.LEFT ? -gap : gap));
		}
	}

	private static Shape shifted(Shape shape, double dx) {
		return AffineTransform.getTranslateInstance(dx, 0).createTransformedShape(shape);
	}

	/** La pièce centrale fait un demi-tour en grandissant. */
	private static AffineTransform growing(double size) {
		var transform = AffineTransform.getTranslateInstance(StudioOutlines.BLADE_PIVOT_X, StudioOutlines.BLADE_PIVOT_Y);
		transform.rotate(-Math.PI * (1 - size));
		transform.scale(size, size);
		transform.translate(-StudioOutlines.BLADE_PIVOT_X, -StudioOutlines.BLADE_PIVOT_Y);
		return transform;
	}
}
