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
package com.kycox.game.testutil;

import static com.kycox.game.testutil.GameScript.DOWN;
import static com.kycox.game.testutil.GameScript.GHOST_DOWN;
import static com.kycox.game.testutil.GameScript.GHOST_LEFT;
import static com.kycox.game.testutil.GameScript.GHOST_RIGHT;
import static com.kycox.game.testutil.GameScript.GHOST_UP;
import static com.kycox.game.testutil.GameScript.LEFT;
import static com.kycox.game.testutil.GameScript.RIGHT;
import static com.kycox.game.testutil.GameScript.UP;

import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Golden master du jeu (étape 3.5.2d) : deux parties écrites à l'avance, dont
 * le journal doit rester identique à la référence validée par Frédéric.
 * Un écart signale un changement de comportement : bug à corriger, ou nouvelle
 * référence à valider ({@code -Dgolden.update=true}).
 */
@Tag("functional")
class GoldenMasterGameTest {
	/** Deux minutes de jeu. */
	private static final int BEATS = 3000;

	@TempDir
	Path saveDirectory;

	@Test
	void soloGame() {
		var script = GameScript.soloLevelOne()
		        .at(239, LEFT).at(329, UP).at(419, RIGHT).at(519, DOWN).at(599, LEFT).at(699, UP)
		        .at(819, RIGHT).at(899, UP).at(999, LEFT).at(1149, DOWN).at(1299, RIGHT).at(1449, UP)
		        .at(1599, LEFT).at(1749, DOWN).at(1899, RIGHT).at(2049, UP).at(2199, LEFT).at(2399, DOWN)
		        .at(2599, RIGHT).at(2799, UP);
		try (var game = GameDriver.start(42, saveDirectory)) {
			script.play(game, BEATS);
			GoldenMaster.assertMatches("solo-seed42", game.journal().text());
		}
	}

	@Test
	void twoPlayersGame() {
		var script = GameScript.twoPlayersLevelOne()
		        .at(239, LEFT).at(249, GHOST_DOWN).at(329, UP).at(399, GHOST_LEFT).at(419, RIGHT)
		        .at(519, DOWN).at(559, GHOST_DOWN).at(599, LEFT).at(699, UP).at(719, GHOST_RIGHT)
		        .at(819, RIGHT).at(879, GHOST_UP).at(899, UP).at(999, LEFT).at(1039, GHOST_LEFT)
		        .at(1149, DOWN).at(1199, GHOST_DOWN).at(1299, RIGHT).at(1449, UP).at(1499, GHOST_RIGHT)
		        .at(1599, LEFT).at(1749, DOWN).at(1799, GHOST_UP).at(1899, RIGHT).at(2049, UP)
		        .at(2099, GHOST_LEFT).at(2199, LEFT).at(2399, DOWN).at(2449, GHOST_DOWN).at(2599, RIGHT)
		        .at(2799, UP);
		try (var game = GameDriver.start(42, saveDirectory)) {
			script.play(game, BEATS);
			GoldenMaster.assertMatches("two-players-seed42", game.journal().text());
		}
	}
}
