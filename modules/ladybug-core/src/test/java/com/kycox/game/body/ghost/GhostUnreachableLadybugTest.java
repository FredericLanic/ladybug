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
package com.kycox.game.body.ghost;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.maze.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * Une porte fermée peut enfermer Ladybug (étape 7 bis.1) : il n'existe alors aucun
 * chemin jusqu'à elle. Le fantôme qui la chasse ne plante pas et ne s'arrête pas :
 * il continue de se promener.
 */
class GhostUnreachableLadybugTest {
	private static final String LEVEL = """
	        name: poche
	        start: 1,1
	        regen: 3,1
	        door: 2,2
	        ---
	        #####
	        #...#
	        #####
	        #...#
	        #####
	        """;

	@Test
	@DisplayName("Ladybug enfermée derrière une porte fermée : le fantôme se promène au lieu de planter")
	void ghostKeepsWanderingWhenLadybugIsShutIn() {
		var maze = LevelFixtures.mazeOf(new FileLevel(LevelParser.parse("test", LEVEL)));
		var ghost = Ghosts.named("Fizz");
		var start = Utils.convertBlockPointToGraphicPoint(new Position(1, 1));
		ghost.setPosition(start);
		ghost.setDirection(GameMainConstants.POINT_RIGHT);
		ghost.setSpeedIndex(3);
		ghost.setStatus(GhostStatus.NORMAL);
		var shutIn = new Position(2, 3); // dans la zone fermée, la porte (2,2) est fermée

		for (var beat = 0; beat < 60; beat++) {
			ghost.moveTo(shutIn, maze); // plantait avec une NullPointerException
		}

		assertThat(ghost.getPosition()).as("il continue de bouger").isNotEqualTo(start);
	}
}
