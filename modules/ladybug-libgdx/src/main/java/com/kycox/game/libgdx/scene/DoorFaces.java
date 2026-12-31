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

	/** Le sens dans lequel on traverse la porte ; ses faces sont en travers. */
	private enum Passage {
		SIDEWAYS(1, 0), UPRIGHT(0, 1);

		private final int dx;
		private final int dy;

		Passage(int dx, int dy) {
			this.dx = dx;
			this.dy = dy;
		}

		/** Un trait en travers du passage, entre deux distances du coin de la face. */
		Segment across(int left, int top, int from, int to) {
			return new Segment(left + from * dy, top + from * dx, left + to * dy, top + to * dx);
		}
	}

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
		var passage = passageThrough(x, y);
		var blink = door.approached() ? pulse : 0;
		var alpha = (REST_ALPHA + (1 - REST_ALPHA) * blink) * (float) (1 - door.openness());
		var faces = new ArrayList<DoorFace>();
		for (var side = 0; side < 2; side++) {
			var step = side == 0 ? -1 : 1;
			if (isFree(x + step * passage.dx, y + step * passage.dy)) {
				var left = (x + side * passage.dx) * BLOCK_SIZE;
				var top = (y + side * passage.dy) * BLOCK_SIZE;
				// le trait plein n'est effacé que sur la face de droite ou du bas
				var erase = side == 1 ? Optional.of(passage.across(left, top, INSET, BLOCK_SIZE - INSET))
				        : Optional.<Segment>empty();
				faces.add(new DoorFace(erase, dashesOf(passage, left, top), alpha));
			}
		}
		return faces;
	}

	/** Le passage va dans le sens où il y a le plus de voisines libres. */
	private Passage passageThrough(int x, int y) {
		return freeCount(x - 1, y, x + 1, y) > freeCount(x, y - 1, x, y + 1) ? Passage.SIDEWAYS : Passage.UPRIGHT;
	}

	private int freeCount(int firstX, int firstY, int secondX, int secondY) {
		return (isFree(firstX, firstY) ? 1 : 0) + (isFree(secondX, secondY) ? 1 : 0);
	}

	private boolean isFree(int column, int row) {
		return column >= 0 && column < columns && row >= 0 && row < rows
		        && !cells.get(row * columns + column).notAccessible();
	}

	private static List<Segment> dashesOf(Passage passage, int left, int top) {
		var dashes = new ArrayList<Segment>();
		for (var from = INSET; from < BLOCK_SIZE - INSET; from += DASH + GAP) {
			dashes.add(passage.across(left, top, from, Math.min(from + DASH, BLOCK_SIZE - INSET)));
		}
		return dashes;
	}
}
