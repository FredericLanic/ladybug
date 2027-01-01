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
package com.kycox.game.presentation.intro;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.DoubleFunction;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Un tracé écrit comme dans un fichier SVG, que chaque interface dessine à sa façon. Seules les commandes absolues
 * dont le logo se sert sont comprises : {@code M L H V Q C Z}, chacune écrite devant ses nombres. Un contour dans
 * un autre y fait un trou (règle pair-impair).
 */
public record Outline(List<Step> steps) {
	/** La longueur visée des petits segments qui remplacent une courbe, en unités du logo. */
	private static final double PIECE = 4;
	private static final Pattern TOKEN = Pattern.compile("[A-Za-z]|-?\\d+(?:\\.\\d+)?");

	/** Un geste du tracé. */
	public sealed interface Step {
	}

	public record Move(LogoPoint to) implements Step {
	}

	public record Line(LogoPoint to) implements Step {
	}

	public record Quad(LogoPoint control, LogoPoint to) implements Step {
	}

	public record Cubic(LogoPoint first, LogoPoint second, LogoPoint to) implements Step {
	}

	public record Close() implements Step {
	}

	/** @throws IllegalArgumentException si le tracé contient une commande inconnue */
	public static Outline parse(String svg) {
		var tokens = TOKEN.matcher(svg).results().map(MatchResult::group)
		        .collect(Collectors.toCollection(ArrayDeque::new));
		var steps = new ArrayList<Step>();
		var here = new LogoPoint(0, 0);
		while (!tokens.isEmpty()) {
			var step = read(tokens.remove(), tokens, here);
			steps.add(step);
			here = endOf(step, here);
		}
		return new Outline(List.copyOf(steps));
	}

	/** Chaque contour, courbes remplacées par de petits segments. */
	public List<List<LogoPoint>> polylines() {
		var polylines = new ArrayList<List<LogoPoint>>();
		var current = new ArrayList<LogoPoint>();
		for (var step : steps) {
			switch (step) {
			case Move(var to) -> {
				current = new ArrayList<>(List.of(to));
				polylines.add(current);
			}
			case Line(var to) -> current.add(to);
			case Quad(var control, var to) -> {
				var from = current.getLast();
				flatten(current, from.distanceTo(control) + control.distanceTo(to),
				        t -> from.towards(control, t).towards(control.towards(to, t), t));
			}
			case Cubic(var first, var second, var to) -> {
				var from = current.getLast();
				flatten(current, from.distanceTo(first) + first.distanceTo(second) + second.distanceTo(to),
				        t -> cubic(from, first, second, to, t));
			}
			case Close() -> current.add(current.getFirst());
			}
		}
		return polylines;
	}

	public LogoBounds bounds() {
		var points = polylines().stream().flatMap(List::stream).toList();
		var xs = points.stream().mapToDouble(LogoPoint::x).summaryStatistics();
		var ys = points.stream().mapToDouble(LogoPoint::y).summaryStatistics();
		return new LogoBounds(xs.getMin(), ys.getMin(), xs.getMax(), ys.getMax());
	}

	private static Step read(String command, Deque<String> tokens, LogoPoint here) {
		return switch (command) {
		case "M" -> new Move(point(tokens));
		case "L" -> new Line(point(tokens));
		case "H" -> new Line(new LogoPoint(number(tokens), here.y()));
		case "V" -> new Line(new LogoPoint(here.x(), number(tokens)));
		case "Q" -> new Quad(point(tokens), point(tokens));
		case "C" -> new Cubic(point(tokens), point(tokens), point(tokens));
		case "Z" -> new Close();
		default -> throw new IllegalArgumentException("Commande de tracé inconnue : " + command);
		};
	}

	private static LogoPoint endOf(Step step, LogoPoint here) {
		return switch (step) {
		case Move(var to) -> to;
		case Line(var to) -> to;
		case Quad(var control, var to) -> to;
		case Cubic(var first, var second, var to) -> to;
		case Close() -> here;
		};
	}

	private static LogoPoint point(Deque<String> tokens) {
		return new LogoPoint(number(tokens), number(tokens));
	}

	private static double number(Deque<String> tokens) {
		return Double.parseDouble(tokens.remove());
	}

	private static void flatten(List<LogoPoint> polyline, double length, DoubleFunction<LogoPoint> curve) {
		var pieces = Math.max(1, (int) Math.ceil(length / PIECE));
		for (var piece = 1; piece <= pieces; piece++) {
			polyline.add(curve.apply((double) piece / pieces));
		}
	}

	private static LogoPoint cubic(LogoPoint from, LogoPoint first, LogoPoint second, LogoPoint to, double t) {
		var a = from.towards(first, t);
		var b = first.towards(second, t);
		var c = second.towards(to, t);
		return a.towards(b, t).towards(b.towards(c, t), t);
	}
}
