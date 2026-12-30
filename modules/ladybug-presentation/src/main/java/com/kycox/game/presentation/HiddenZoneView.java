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
package com.kycox.game.presentation;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;
import com.kycox.game.visibility.VisibilityRule;

/**
 * Ce qu'on a le droit de montrer d'un labyrinthe à zones cachées : le serveur
 * n'envoie que cela au navigateur, et l'écran libGDX ne dessine que cela.
 */
public final class HiddenZoneView {
	/** Ouverture à partir de laquelle une porte laisse passer, comme à l'écran du bureau. */
	private static final double PASSABLE_FROM = 0.5;

	private final MazeSnapshot maze;
	private final VisibilityRule visibility;
	private final Set<Position> revealed;

	public HiddenZoneView(MazeSnapshot maze, VisibilityRule visibility) {
		this.maze = maze;
		this.visibility = visibility;
		this.revealed = visibility.revealedHiddenCells(maze.hiddenCells());
	}

	/** Les cases cachées qu'un personnage révèle. */
	public List<CellSnapshot> revealedCells() {
		return maze.cells().stream().filter(cell -> revealed.contains(cell.coordinate())).toList();
	}

	/** Les cases hors des zones cachées : leur contenu se voit toujours. */
	public List<CellSnapshot> cellsInTheOpen() {
		return maze.cells().stream().filter(cell -> !maze.hiddenCells().contains(cell.coordinate())).toList();
	}

	/**
	 * Les cases hors zone cachée qui entourent une case révélée (diagonales
	 * comprises, comme le déguisement), et les portes ouvertes qui mènent à une
	 * zone : sans leur vraie forme, les traits des murs ne se raccordent pas.
	 */
	public List<CellSnapshot> cellsAroundRevealed() {
		var openDoors = maze.doors().stream().filter(door -> door.openness() >= PASSABLE_FROM).map(DoorSnapshot::cell)
		        .filter(cell -> touches(cell, maze.hiddenCells())).collect(Collectors.toSet());
		return cellsInTheOpen().stream()
		        .filter(cell -> openDoors.contains(cell.coordinate()) || touches(cell.coordinate(), revealed))
		        .toList();
	}

	/** Les portes, sauf celles enfermées dans une zone que personne ne voit. */
	public List<DoorSnapshot> doors() {
		return maze.doors().stream().filter(door -> !isBuried(door.cell())).toList();
	}

	/** Les fantômes, sauf ceux d'une zone que personne ne révèle. */
	public List<GhostSnapshot> shownGhosts(List<GhostSnapshot> ghosts) {
		return ghosts.stream()
		        .filter(ghost -> !visibility.isInsideUnrevealedHiddenZone(ghost.position(), maze.hiddenCells()))
		        .toList();
	}

	/** L'une des 8 cases autour de {@code cell}, ou elle-même, est dans {@code cells}. */
	private static boolean touches(Position cell, Set<Position> cells) {
		return cells.stream()
		        .anyMatch(near -> Math.abs(near.x() - cell.x()) <= 1 && Math.abs(near.y() - cell.y()) <= 1);
	}

	/** Cette case et ses quatre voisines sont-elles toutes cachées et non révélées ? */
	private boolean isBuried(Position cell) {
		return List.of(cell, cell.translate(-1, 0), cell.translate(1, 0), cell.translate(0, -1), cell.translate(0, 1))
		        .stream().allMatch(near -> maze.hiddenCells().contains(near) && !revealed.contains(near));
	}
}
