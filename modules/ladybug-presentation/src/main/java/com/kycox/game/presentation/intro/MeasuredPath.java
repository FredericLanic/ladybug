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
package com.kycox.game.presentation.intro;

import java.util.ArrayList;
import java.util.List;

/** Un chemin d'un seul trait, qu'on parcourt en distance depuis son départ. */
public final class MeasuredPath {
	private record Piece(LogoPoint from, LogoPoint to) {
		double length() {
			return from.distanceTo(to);
		}
	}

	private final Outline outline;
	private final List<Piece> pieces;
	private final double length;

	public MeasuredPath(Outline outline) {
		this.outline = outline;
		this.pieces = piecesOf(outline);
		this.length = pieces.stream().mapToDouble(Piece::length).sum();
	}

	public Outline outline() {
		return outline;
	}

	public double length() {
		return length;
	}

	public LogoPoint start() {
		return pieces.getFirst().from();
	}

	/** Le point à cette distance du départ ; avant le départ ou après l'arrivée, le bout du chemin. */
	public LogoPoint pointAt(double distance) {
		var left = Math.max(0, distance);
		for (var piece : pieces) {
			if (left < piece.length()) {
				return piece.from().towards(piece.to(), left / piece.length());
			}
			left -= piece.length();
		}
		return pieces.getLast().to();
	}

	/** Le début du chemin, sur cette longueur, en une ligne brisée. */
	public List<LogoPoint> beginning(double distance) {
		var points = new ArrayList<>(List.of(start()));
		var left = distance;
		for (var piece : pieces) {
			if (left <= 0) {
				break;
			}
			points.add(left < piece.length() ? piece.from().towards(piece.to(), left / piece.length()) : piece.to());
			left -= piece.length();
		}
		return points;
	}

	/** La distance à parcourir pour arriver au plus près de ce point. */
	public double distanceNearestTo(LogoPoint point) {
		var walked = 0.0;
		var nearest = 0.0;
		var smallestGap = start().distanceTo(point);
		for (var piece : pieces) {
			walked += piece.length();
			var gap = piece.to().distanceTo(point);
			if (gap < smallestGap) {
				smallestGap = gap;
				nearest = walked;
			}
		}
		return nearest;
	}

	private static List<Piece> piecesOf(Outline outline) {
		var pieces = new ArrayList<Piece>();
		for (var polyline : outline.polylines()) {
			for (var i = 1; i < polyline.size(); i++) {
				pieces.add(new Piece(polyline.get(i - 1), polyline.get(i)));
			}
		}
		return pieces;
	}
}
