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
import static com.kycox.game.tools.GameMainConstants.NOFRUITID;

import java.util.List;
import java.util.stream.IntStream;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.snapshot.OpeningStep;
import com.kycox.game.tools.Position;

/** Des photos de partie construites à la main : un couloir de cinq cases. */
final class Snapshots {
	static final int LENGTH = 5;

	private Snapshots() {
	}

	static Position pixels(int cell) {
		return new Position(cell * BLOCK_SIZE, 0);
	}

	static CellSnapshot cell(int x, boolean point, boolean teleportation, int fruit) {
		return new CellSnapshot(new Position(x, 0), false, true, false, true, false, point, false, false,
		        teleportation, fruit);
	}

	static List<CellSnapshot> corridor() {
		return IntStream.range(0, LENGTH).mapToObj(x -> cell(x, false, false, NOFRUITID)).toList();
	}

	static MazeSnapshot maze(List<CellSnapshot> cells) {
		return new MazeSnapshot(1, LENGTH, 1, cells);
	}

	static LadybugSnapshot ladybug(Position position, LadybugStatus status, boolean protectedFromGhosts) {
		return new LadybugSnapshot("Ladybug", com.kycox.game.body.ladybug.LadybugColor.BLUE, position,
		        new Position(position.x() / BLOCK_SIZE, 0), new Position(1, 0), status, 3, false, 0, false, false, 1000,
		        protectedFromGhosts);
	}

	static LadybugSnapshot ladybug(Position position) {
		return ladybug(position, LadybugStatus.NORMAL, false);
	}

	static GhostSnapshot ghost(Position position, GhostStatus status, boolean camouflage) {
		return new GhostSnapshot("Krok", GhostColor.RED, position, new Position(position.x() / BLOCK_SIZE, 0),
		        new Position(0, 0), status, true, 3, camouflage, false, false, 0, null, 0, null);
	}

	static GameSnapshot snapshot(GameStatus status, MazeSnapshot maze, LadybugSnapshot ladybug,
	        List<GhostSnapshot> ghosts) {
		return new GameSnapshot(status, 1, 10, 1, ladybug, ghosts, maze, false, LevelRendering.values()[0], List.of(),
		        List.of());
	}

	static GameSnapshot inGame(LadybugSnapshot ladybug, GhostSnapshot... ghosts) {
		return snapshot(GameStatus.IN_GAME, maze(corridor()), ladybug, List.of(ghosts));
	}

	static GameSnapshot opening(OpeningStep step) {
		return snapshot(GameStatus.LEVEL_STARTING, maze(corridor()), ladybug(pixels(0)), List.of()).withOpening(step);
	}
}
