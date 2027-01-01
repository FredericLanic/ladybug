/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

import com.kycox.game.presentation.intro.LogoLetter;
import com.kycox.game.presentation.intro.Outline;

/** Les tracés de l'intro, en formes Java 2D. */
final class AwtShapes {
	private AwtShapes() {
	}

	static Path2D of(Outline outline) {
		// pair-impair : un contour dans un autre y fait un trou (le rond du « o »)
		var shape = new Path2D.Double(Path2D.WIND_EVEN_ODD);
		for (var step : outline.steps()) {
			switch (step) {
			case Outline.Move(var to) -> shape.moveTo(to.x(), to.y());
			case Outline.Line(var to) -> shape.lineTo(to.x(), to.y());
			case Outline.Quad(var control, var to) -> shape.quadTo(control.x(), control.y(), to.x(), to.y());
			case Outline.Cubic(var first, var second, var to) ->
			    shape.curveTo(first.x(), first.y(), second.x(), second.y(), to.x(), to.y());
			case Outline.Close() -> shape.closePath();
			}
		}
		return shape;
	}

	/** La lettre sous le poids de Ladybug. */
	static Shape pressed(LogoLetter letter, double weight) {
		var press = letter.pressedBy(weight);
		var transform = new AffineTransform(1, 0, 0, press.scale(), 0, press.shift());
		return transform.createTransformedShape(of(letter.outline()));
	}
}
