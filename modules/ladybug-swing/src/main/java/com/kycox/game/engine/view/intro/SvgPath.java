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

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Lit un tracé écrit comme dans un fichier SVG et en fait une forme Java 2D. Seules les commandes absolues dont le
 * logo se sert sont comprises : {@code M L H V Q C Z}, chacune écrite devant ses nombres.
 */
final class SvgPath {
	private static final Pattern TOKEN = Pattern.compile("[A-Za-z]|-?\\d+(?:\\.\\d+)?");

	private final Deque<String> tokens;
	/** Pair-impair : un contour dans un autre y fait un trou (le rond du « o »). */
	private final Path2D.Double shape = new Path2D.Double(Path2D.WIND_EVEN_ODD);

	private SvgPath(String outline) {
		tokens = TOKEN.matcher(outline).results().map(MatchResult::group)
		        .collect(Collectors.toCollection(ArrayDeque::new));
	}

	/** @throws IllegalArgumentException si le tracé contient une commande inconnue */
	static Path2D parse(String outline) {
		return new SvgPath(outline).read();
	}

	private Path2D read() {
		while (!tokens.isEmpty()) {
			append(tokens.remove());
		}
		return shape;
	}

	private void append(String command) {
		switch (command) {
		case "M" -> shape.moveTo(number(), number());
		case "L" -> shape.lineTo(number(), number());
		case "H" -> shape.lineTo(number(), here().getY());
		case "V" -> shape.lineTo(here().getX(), number());
		case "Q" -> shape.quadTo(number(), number(), number(), number());
		case "C" -> shape.curveTo(number(), number(), number(), number(), number(), number());
		case "Z" -> shape.closePath();
		default -> throw new IllegalArgumentException("Commande de tracé inconnue : " + command);
		}
	}

	private Point2D here() {
		return shape.getCurrentPoint();
	}

	private double number() {
		return Double.parseDouble(tokens.remove());
	}
}
