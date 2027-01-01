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

import java.util.List;
import java.util.stream.Stream;

/**
 * Le bleu qui gagne les chemins du logo derrière Ladybug : très pâle près d'elle, il fonce avec la distance. Aux
 * croisements, il part aussi de lui-même dans les chemins qu'elle ne prend pas.
 *
 * <p>La traînée est plus large que les chemins : le logo, dessiné par-dessus, en cache les bords.
 */
public final class TrailPlan {
	/** Le début d'un chemin, à tracer dans cette couleur (0xRRVVBB). */
	public record Stroke(MeasuredPath path, double length, int color) {
	}

	/** Une nuance, et la distance derrière la tête de la traînée où elle commence. */
	private record Shade(double delay, int color) {
	}

	/** Un chemin à bleuir, et la distance que Ladybug doit parcourir avant qu'il commence. */
	private record Lane(MeasuredPath path, double delay) {
		static Lane startingFromTheRoad(String outline) {
			var path = new MeasuredPath(Outline.parse(outline));
			return new Lane(path, LadybugRun.ROAD.distanceNearestTo(path.start()));
		}
	}

	/** De la plus pâle à la plus foncée. */
	private static final List<Shade> SHADES = List.of(new Shade(0, 0xDBE7FF), new Shade(50, 0xBCD3FF),
	        new Shade(110, 0x9DC0FF), new Shade(180, 0x7EAAFF), new Shade(260, 0x5D94FF), new Shade(350, 0x3D7EFF));

	private static final List<Lane> LANES = Stream.concat(Stream.of(new Lane(LadybugRun.ROAD, 0)), Stream.of(
	        // le bas de l'ouverture du C
	        "M501.5 541 H564",
	        // le tour de l'intérieur du C, puis la courbe du haut de la pièce centrale
	        """
	        M440 541 C388.4 541 346.5 499.1 346.5 447.5 C346.5 395.9 388.4 354 440 354 H478
	        C505 356 523 385 523 412 C523 432 512 436 514 455""",
	        // le milieu du C
	        """
	        M428 488 Q424 500 415 493 C388.5 493 367 471.5 367 445 C367 418.5 388.5 397 415 397
	        Q416 400 414 410 V470 L396 478""",
	        // le bras du haut du K
	        "M584 472 L579 446 L714 252").map(Lane::startingFromTheRoad)).toList();

	/** Là où le bleu a le droit d'aller : il ne déborde pas par les ouvertures du logo. */
	public static final Outline INSIDE_THE_LOGO = Outline.parse("""
	        M200 255 H564 V636 H200 Z M564 411 L690 255 H735 V636 H690 L564 532 Z""");
	public static final float WIDTH = 58;

	private TrailPlan() {
	}

	/**
	 * Ce qu'il faut tracer, dans l'ordre : nuance par nuance, une plus pâle ne recouvre jamais une plus foncée.
	 *
	 * @param distance le chemin déjà parcouru par Ladybug dans le logo
	 */
	public static List<Stroke> at(double distance) {
		return Stream.iterate(0, rank -> rank < SHADES.size(), rank -> rank + 1)
		        .flatMap(rank -> LANES.stream().filter(lane -> !isHiddenByTheNextShade(lane, rank, distance))
		                .map(lane -> new Stroke(lane.path(), lengthOf(lane, rank, distance), SHADES.get(rank).color())))
		        .filter(stroke -> stroke.length() > 0).toList();
	}

	private static double lengthOf(Lane lane, int rank, double distance) {
		return distance - lane.delay() - SHADES.get(rank).delay();
	}

	/** Une nuance que la suivante recouvre jusqu'au bout du chemin ne se voit plus : inutile de la dessiner. */
	private static boolean isHiddenByTheNextShade(Lane lane, int rank, double distance) {
		return rank + 1 < SHADES.size() && lengthOf(lane, rank + 1, distance) >= lane.path().length();
	}
}
