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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;
import com.kycox.game.visibility.VisibilityRule;

/** Un couloir de 20 cases dont les cases 10 à 19 sont cachées. */
class HiddenZoneViewTest {
	private static final int LENGTH = 20;
	private static final Set<Position> HIDDEN = IntStream.range(10, LENGTH).mapToObj(x -> new Position(x, 0))
	        .collect(Collectors.toSet());

	@Test
	@DisplayName("personne près de la zone : rien n'en sort")
	void nothingLeavesTheZoneWhileNobodyLooks() {
		var view = view(List.of(), 0);

		assertThat(view.revealedCells()).isEmpty();
		assertThat(view.cellsAroundRevealed()).isEmpty();
		assertThat(view.cellsInTheOpen()).extracting(CellSnapshot::coordinate).hasSize(10)
		        .doesNotContainAnyElementsOf(HIDDEN);
	}

	@Test
	@DisplayName("dans la zone, seules les cases proches et leur entrée se montrent")
	void lookingIntoTheZoneRevealsTheNearbyCells() {
		var view = view(List.of(), 10);

		assertThat(view.revealedCells()).extracting(CellSnapshot::coordinate).contains(new Position(10, 0))
		        .doesNotContain(new Position(19, 0));
		assertThat(view.cellsAroundRevealed()).extracting(CellSnapshot::coordinate)
		        .containsExactly(new Position(9, 0));
	}

	@Test
	@DisplayName("une porte ouverte vers la zone montre sa forme, une porte loin d'elle non")
	void anOpenDoorIntoTheZoneShowsItsShape() {
		var near = new DoorSnapshot(new Position(9, 0), 1);
		var far = new DoorSnapshot(new Position(2, 0), 1);

		var view = view(List.of(near, far), 0);

		assertThat(view.cellsAroundRevealed()).extracting(CellSnapshot::coordinate)
		        .containsExactly(new Position(9, 0));
	}

	@Test
	@DisplayName("une porte enfermée dans la zone ne se montre pas")
	void aDoorBuriedInTheZoneIsNotShown() {
		var entrance = new DoorSnapshot(new Position(10, 0), 0);
		var buried = new DoorSnapshot(new Position(15, 0), 0);

		// en ligne droite, les voisines du dessus et du dessous sont hors zone : on les cache aussi
		var cells = corridor();
		var hidden = IntStream.range(14, 17).boxed().flatMap(x -> IntStream.of(-1, 0, 1)
		        .mapToObj(y -> new Position(x, y))).collect(Collectors.toSet());
		var maze = new MazeSnapshot(1, LENGTH, 1, cells, List.of(entrance, buried), hidden);
		var view = new HiddenZoneView(maze, visibility(0));

		assertThat(view.doors()).containsExactly(entrance);
	}

	@Test
	@DisplayName("un fantôme d'une zone que personne ne révèle n'est pas montré")
	void aGhostInAnUnrevealedZoneIsNotShown() {
		var outside = ghostAt(5);
		var inside = ghostAt(11);

		assertThat(view(List.of(), 0).shownGhosts(List.of(outside, inside))).containsExactly(outside);
		assertThat(view(List.of(), 10).shownGhosts(List.of(outside, inside))).containsExactly(outside, inside);
	}

	private static GhostSnapshot ghostAt(int cell) {
		var pixels = new Position(cell * GameMainConstants.BLOCK_SIZE, 0);
		return new GhostSnapshot("Krok", GhostColor.RED, pixels, new Position(cell, 0), new Position(0, 0),
		        GhostStatus.NORMAL, true, 3, false, false, false, 0, null, 0, null);
	}

	private static HiddenZoneView view(List<DoorSnapshot> doors, int observer) {
		var maze = new MazeSnapshot(1, LENGTH, 1, corridor(), doors, HIDDEN);
		return new HiddenZoneView(maze, visibility(observer));
	}

	private static VisibilityRule visibility(int observer) {
		var pixels = new Position(observer * GameMainConstants.BLOCK_SIZE, 0);
		return new VisibilityRule(true, List.of(pixels), Perception.STANDARD);
	}

	private static List<CellSnapshot> corridor() {
		return IntStream.range(0, LENGTH).mapToObj(x -> new CellSnapshot(new Position(x, 0), false, true, false, true,
		        false, true, false, false, false, GameMainConstants.NOFRUITID)).toList();
	}
}
