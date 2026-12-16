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

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.input.InputSource;

/**
 * Une partie jouée seule par un Ladybug de l'ordinateur, sans aucune touche : le
 * pilote doit mener le niveau 1 jusqu'au niveau 2 sans qu'une règle du jeu soit
 * cassée, et la partie reste la même d'une exécution à l'autre (journal de
 * référence {@code computer-seed3}, à valider par Frédéric après un changement
 * voulu : {@code -Dgolden.update=true}).
 */
@Tag("functional")
class ComputerLadybugGameTest {
	/** Au plus 5 minutes de jeu pour atteindre le niveau 2. */
	private static final int MAX_BEATS = 5 * 60 * 25;
	/** Après l'arrivée au niveau 2, encore 10 s dans le journal. */
	private static final int BEATS_AFTER_LEVEL_TWO = 250;

	@TempDir
	Path saveDirectory;

	@Test
	void theComputerLadybugReachesLevelTwoAndNoRuleIsBroken() {
		var seed = 3L;
		var rules = new GameRules(seed);
		try (var game = GameDriver.start(seed, saveDirectory)) {
			GameScript.soloLevelOne().play(game, GameScript.START_BEAT + 2);
			var ladybug = game.bean(LadybugsGroup.class).getLadybugs().get(0);
			ladybug.setComputed(true);
			var levelTwoBeat = -1;
			while (game.beatCount() < MAX_BEATS) {
				game.beat();
				rules.check(game);
				if (levelTwoBeat < 0 && game.model().getCurrentProgramStatus().getNumLevel() == 2) {
					levelTwoBeat = game.beatCount();
				}
				if (levelTwoBeat > 0 && game.beatCount() >= levelTwoBeat + BEATS_AFTER_LEVEL_TWO) {
					break;
				}
			}
			assertThat(levelTwoBeat).as("beat where level 2 is reached").isPositive();
			assertThat(ladybug.getPlayerInput().lastSource()).contains(InputSource.COMPUTER);
			GoldenMaster.assertMatches("computer-seed3", game.journal().text());
		}
	}
}
