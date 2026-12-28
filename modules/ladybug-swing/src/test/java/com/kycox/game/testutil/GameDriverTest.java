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

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.game.GameStatus;

/**
 * Le banc d'essai pilote le vrai jeu, sans écran (étape 3.5.2a).
 */
@Tag("integration")
class GameDriverTest {
	@TempDir
	Path saveDirectory;

	@Test
	void theGameGoesFromPresentationToInGameLikeWithTheKeyboard() {
		try (var game = GameDriver.start(42, saveDirectory)) {
			var presentation = game.beatsUntil(GameStatus.PROGRAM_PRESENTATION, 200);
			// plus d'écran d'accueil : le menu vient au battement suivant
			assertThat(presentation).isBetween(1, 3);

			game.beat();
			game.keys().startGame(); // entrée Solo
			var startBeat = game.beatCount();
			var inGame = game.beatsUntil(GameStatus.IN_GAME, 500);

			// les étapes du départ, une seconde chacune : 5 s, soit 125 battements
			assertThat(inGame - startBeat).isBetween(122, 130);
		}
	}

	@Test
	void pressingStartBeforeThePresentationHasBeatenDoesNotCrash() {
		// dette D23 (corrigée en 4.2) : les actions des fantômes n'existaient qu'après le
		// premier battement de l'écran de présentation ; « S » pressé plus tôt plantait
		// (le clavier et la manette n'envoient « S » que pendant la présentation)
		try (var game = GameDriver.start(42, saveDirectory)) {
			game.beatsUntil(GameStatus.PROGRAM_PRESENTATION, 200);
			game.keys().startGame(); // avant le premier battement de présentation

			assertThat(game.beatsUntil(GameStatus.IN_GAME, 500)).isPositive();
		}
	}

	@Test
	void ladybugMovesWhenTheTestPressesAnArrow() {
		try (var game = GameDriver.start(42, saveDirectory)) {
			startLevelOne(game);
			var before = game.model().getLadybug().getPositionBlock();

			game.inputs().ladybug().request(GameMainConstants.POINT_LEFT); // flèche gauche
			game.beats(30);

			assertThat(game.model().getLadybug().getPositionBlock()).isNotEqualTo(before);
		}
	}

	@Test
	void theSavedLevelGoesInTheTestDirectory() {
		try (var game = GameDriver.start(42, saveDirectory)) {
			startLevelOne(game);
		}
		assertThat(Files.exists(saveDirectory.resolve("numLevel.txt"))).isTrue();
	}

	static void startLevelOne(GameDriver game) {
		game.beatsUntil(GameStatus.PROGRAM_PRESENTATION, 200);
		game.beat();
		game.keys().startGame();
		game.beatsUntil(GameStatus.IN_GAME, 500);
	}
}
