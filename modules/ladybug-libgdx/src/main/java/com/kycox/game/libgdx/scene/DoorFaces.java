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

import static com.kycox.game.tools.GameMainConstants.BLOCK_SIZE;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;

/** Le dessin des portes (porté de {@code doors.ts}). */
final class DoorFaces {
	private static final int DASH = 6;
	private static final int GAP = 5;
	/** Retrait aux deux bouts de la face, pour ne pas toucher les coins arrondis. */
	private static final int INSET = 4;
	/** Ouverture à partir de laquelle la porte laisse passer : ce n'est plus un mur. */
	private static final double PASSABLE_FROM = 0.5;
	private static final float REST_ALPHA = 190 / 255f;

	private final List<CellSnapshot> cells;
	private final int columns;
	private final int rows;

	/** @param cells les cases à l'écran : une case cachée y est un mur, sa face n'est donc pas dessinée */
	DoorFaces(List<CellSnapshot> cells, int columns, int rows) {
		this.cells = cells;
		this.columns = columns;
		this.rows = rows;
	}

	List<DoorFace> of(List<DoorSnapshot> doors, float pulse) {
		return doors.stream().filter(door -> door.openness() < PASSABLE_FROM)
		        .flatMap(door -> facesOf(door, pulse).stream()).toList();
	}

	private List<DoorFace> facesOf(DoorSnapshot door, float pulse) {
		var x = door.cell().x();
		var y = door.cell().y();
		// le passage va dans le sens où il y a le plus de voisines libres
		var sideways = freeCount(x - 1, y, x + 1, y) > freeCount(x, y - 1, x, y + 1);
		var blink = door.approached() ? pulse : 0;
		var alpha = (REST_ALPHA + (1 - REST_ALPHA) * blink) * (float) (1 - door.openness());
		var faces = new ArrayList<DoorFace>();
		for (var side = 0; side < 2; side++) {
			var step = side == 0 ? -1 : 1;
			if (isFree(sideways ? x + step : x, sideways ? y : y + step)) {
				var left = x * BLOCK_SIZE + (sideways ? side * BLOCK_SIZE : 0);
				var top = y * BLOCK_SIZE + (sideways ? 0 : side * BLOCK_SIZE);
				// le trait plein n'est effacé que sur la face de droite ou du bas
				var erase = side == 1 ? Optional.of(line(left, top, sideways, INSET, BLOCK_SIZE - INSET))
				        : Optional.<Segment>empty();
				faces.add(new DoorFace(erase, dashesOf(left, top, sideways), alpha));
			}
		}
		return faces;
	}

	private int freeCount(int firstX, int firstY, int secondX, int secondY) {
		return (isFree(firstX, firstY) ? 1 : 0) + (isFree(secondX, secondY) ? 1 : 0);
	}

	private boolean isFree(int column, int row) {
		return column >= 0 && column < columns && row >= 0 && row < rows
		        && !cells.get(row * columns + column).notAccessible();
	}

	private static List<Segment> dashesOf(int left, int top, boolean vertical) {
		var dashes = new ArrayList<Segment>();
		for (var from = INSET; from < BLOCK_SIZE - INSET; from += DASH + GAP) {
			dashes.add(line(left, top, vertical, from, Math.min(from + DASH, BLOCK_SIZE - INSET)));
		}
		return dashes;
	}

	private static Segment line(int left, int top, boolean vertical, int from, int to) {
		return vertical ? new Segment(left, top + from, left, top + to)
		        : new Segment(left + from, top, left + to, top);
	}
}
