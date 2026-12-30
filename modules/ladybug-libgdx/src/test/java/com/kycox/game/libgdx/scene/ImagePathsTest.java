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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.tools.GameMainConstants;

class ImagePathsTest {

	@Test
	@DisplayName("chaque image nommée est dans les ressources")
	void everyImageExists() {
		var paths = new ArrayList<>(List.of(ImagePaths.TELEPORTATION, ImagePaths.HAT, ImagePaths.GREY,
		        ImagePaths.GREY_CAMOUFLAGE, ImagePaths.CAMOUFLAGE));
		IntStream.range(0, 8).forEach(id -> paths.add(ImagePaths.fruit(id)));
		for (var color : GhostColor.values()) {
			paths.add(ImagePaths.ghost(color));
		}
		var directions = List.of(GameMainConstants.POINT_UP, GameMainConstants.POINT_DOWN,
		        GameMainConstants.POINT_LEFT, GameMainConstants.POINT_RIGHT, GameMainConstants.POINT_ZERO);
		directions.forEach(direction -> {
			paths.add(ImagePaths.eyes(direction));
			for (var color : LadybugColor.values()) {
				paths.add(ImagePaths.ladybug(color, "ladybugUp9", direction));
			}
		});

		assertThat(paths).allSatisfy(path -> assertThat(getClass().getResource("/" + path)).as(path).isNotNull());
	}
}
