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

import static com.kycox.game.tools.GameMainConstants.NOFRUITID;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.tools.Position;

/** Un bloc de 3 sur 3 dont certaines cases sont des murs. */
class DoorFacesTest {
	private static DoorFaces faces(int... walls) {
		var cells = IntStream.range(0, 9).mapToObj(i -> new CellSnapshot(new Position(i % 3, i / 3), false, false,
		        false, false, IntStream.of(walls).anyMatch(wall -> wall == i), false, false, false, false, NOFRUITID))
		        .toList();
		return new DoorFaces(cells, 3, 3);
	}

	@Test
	@DisplayName("dans un couloir horizontal, la porte a ses faces à gauche et à droite")
	void aDoorInACorridorHasTwoVerticalFaces() {
		var found = faces(1, 7).of(List.of(new DoorSnapshot(new Position(1, 1), 0)), 0);

		assertThat(found).hasSize(2);
		assertThat(found.get(0).erase()).isEmpty();
		assertThat(found.get(1).erase()).contains(new Segment(96, 52, 96, 92));
		assertThat(found.get(0).dashes()).allMatch(dash -> dash.x1() == 48 && dash.x2() == 48);
	}

	@Test
	@DisplayName("dans un couloir vertical, les faces sont en haut et en bas")
	void aDoorInAShaftHasTwoHorizontalFaces() {
		var found = faces(3, 5).of(List.of(new DoorSnapshot(new Position(1, 1), 0)), 0);

		assertThat(found).hasSize(2);
		assertThat(found.get(1).erase()).contains(new Segment(52, 96, 92, 96));
	}

	@Test
	@DisplayName("ouverte à moitié, la porte disparaît ; approchée, elle pulse")
	void openAndApproachedDoors() {
		var doors = faces(1, 7);

		assertThat(doors.of(List.of(new DoorSnapshot(new Position(1, 1), 0.5)), 0)).isEmpty();
		assertThat(doors.of(List.of(new DoorSnapshot(new Position(1, 1), 0, true)), 1).get(0).alpha()).isEqualTo(1);
		assertThat(doors.of(List.of(new DoorSnapshot(new Position(1, 1), 0)), 1).get(0).alpha())
		        .isEqualTo(190 / 255f);
	}
}
