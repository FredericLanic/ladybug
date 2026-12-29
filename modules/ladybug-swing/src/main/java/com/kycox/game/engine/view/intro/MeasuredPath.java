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

import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/** Un chemin d'un seul trait, qu'on parcourt en distance depuis son départ. */
final class MeasuredPath {
	/** L'écart permis entre une courbe et les petits segments qui la remplacent, en unités du logo. */
	private static final double FLATNESS = 0.2;

	private final Shape shape;
	private final List<Line2D> segments;
	private final double length;

	MeasuredPath(Shape shape) {
		this.shape = shape;
		this.segments = segmentsOf(shape);
		this.length = segments.stream().mapToDouble(MeasuredPath::lengthOf).sum();
	}

	Shape shape() {
		return shape;
	}

	double length() {
		return length;
	}

	Point2D start() {
		return segments.getFirst().getP1();
	}

	/** Le point à cette distance du départ ; avant le départ ou après l'arrivée, le bout du chemin. */
	Point2D pointAt(double distance) {
		var left = Math.max(0, distance);
		for (var segment : segments) {
			var segmentLength = lengthOf(segment);
			if (left < segmentLength) {
				return along(segment, left / segmentLength);
			}
			left -= segmentLength;
		}
		return segments.getLast().getP2();
	}

	/** La distance à parcourir pour arriver au plus près de ce point. */
	double distanceNearestTo(Point2D point) {
		var walked = 0.0;
		var nearest = 0.0;
		var smallestGap = start().distance(point);
		for (var segment : segments) {
			walked += lengthOf(segment);
			var gap = segment.getP2().distance(point);
			if (gap < smallestGap) {
				smallestGap = gap;
				nearest = walked;
			}
		}
		return nearest;
	}

	private static List<Line2D> segmentsOf(Shape shape) {
		var segments = new ArrayList<Line2D>();
		var coordinates = new double[6];
		Point2D previous = null;
		for (var step = shape.getPathIterator(null, FLATNESS); !step.isDone(); step.next()) {
			var type = step.currentSegment(coordinates);
			var current = new Point2D.Double(coordinates[0], coordinates[1]);
			if (type == PathIterator.SEG_LINETO) {
				segments.add(new Line2D.Double(previous, current));
			}
			previous = current;
		}
		return segments;
	}

	private static double lengthOf(Line2D segment) {
		return segment.getP1().distance(segment.getP2());
	}

	private static Point2D along(Line2D segment, double share) {
		return new Point2D.Double(segment.getX1() + (segment.getX2() - segment.getX1()) * share,
		        segment.getY1() + (segment.getY2() - segment.getY1()) * share);
	}
}
