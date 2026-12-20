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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.constant.game.GameStatus;

/**
 * Marathon des niveaux inventés (étape 7F-3) : le {@link AimingBot} joue plusieurs
 * parties de suite à partir du niveau 9, avec les règles du jeu contrôlées à chaque
 * battement ({@link GameRules}, dont l'anti ping-pong des téléporteurs). Long : il
 * ne tourne que sur demande, {@code -Dmarathon.parties=20 -Dmarathon.levels=50}.
 *
 * <p>{@code -Dmarathon.first=N} (1 par défaut) fait commencer à la partie N : {@code first=3, parties=2} joue
 * les parties 3 et 4. Chaque partie a sa propre graine (son numéro), ce qui permet de répartir les parties
 * entre plusieurs processus ({@code scripts/marathon-parallele.cmd}).</p>
 */
@EnabledIfSystemProperty(named = "marathon.parties", matches = "\\d+")
@Tag("functional")
class GeneratedMarathonTest {
	private static final int FIRST_GENERATED_LEVEL = 9;
	/** Battements sans changement de niveau avant de déclarer le robot bloqué (≈ 20 min de jeu). */
	private static final int MAX_BEATS_PER_LEVEL = 30_000;

	@TempDir
	Path saveDirectory;

	private record Outcome(int party, int levelsCompleted, int deaths, int beats, String problem) {
	}

	@Test
	void marathon() throws IOException {
		var first = Integer.getInteger("marathon.first", 1);
		var parties = Integer.getInteger("marathon.parties");
		var levels = Integer.getInteger("marathon.levels", 50);
		var outcomes = new ArrayList<Outcome>();
		for (var party = first; party < first + parties; party++) {
			var started = System.currentTimeMillis();
			var outcome = play(party, levels);
			outcomes.add(outcome);
			System.out.printf("MARATHON partie %d : %d/%d niveaux, %d morts, %d battements, %d s, %s%n", party,
			        outcome.levelsCompleted(), levels, outcome.deaths(), outcome.beats(),
			        (System.currentTimeMillis() - started) / 1000, outcome.problem() == null ? "OK" : outcome.problem());
		}
		assertThat(outcomes).as("parties avec un problème").allSatisfy(o -> assertThat(o.problem()).isNull());
	}

	private Outcome play(int party, int levels) throws IOException {
		Files.writeString(saveDirectory.resolve("numLevel.txt"), Integer.toString(FIRST_GENERATED_LEVEL - 1));
		var lastLevel = FIRST_GENERATED_LEVEL + levels - 1;
		var deaths = 0;
		try (var game = GameDriver.start(party, saveDirectory)) {
			var bot = new AimingBot();
			var rules = new GameRules(party);
			game.beats(GameScript.START_BEAT);
			game.keys().startGame();
			game.beat();
			game.keys().initializeLevelNumAndStartGame(false);
			var level = 0;
			var beatsOnLevel = 0;
			var wasInGame = false;
			try {
				while (true) {
					var current = game.model().getCurrentProgramStatus().getNumLevel();
					if (current > lastLevel) {
						break;
					}
					if (current != level) {
						level = current;
						beatsOnLevel = 0;
					}
					if (++beatsOnLevel > MAX_BEATS_PER_LEVEL) {
						return new Outcome(party, Math.max(0, level - FIRST_GENERATED_LEVEL), deaths, game.beatCount(),
						        "robot bloqué au niveau " + level);
					}
					var status = game.status();
					if (status == GameStatus.IN_GAME) {
						wasInGame = true;
						var direction = bot.decide(game.model());
						if (direction != null) {
							game.inputs().ladybug().request(direction);
						}
					} else if (status == GameStatus.PROGRAM_PRESENTATION && wasInGame) {
						// fin de partie : on reprend au niveau en cours, comme « garder le niveau »
						deaths++;
						wasInGame = false;
						game.keys().startGame();
						game.beat();
						game.keys().initializeLevelNumAndStartGame(false);
					}
					game.beat();
					rules.check(game);
					for (var ghost : game.model().getGroupGhosts().getGhosts()) {
						var block = game.model().getMaze().getScreenBlock(ghost.getPositionBlock());
						if (block != null && block.isNotAccessible() && ghost.isPerfectOnABlock()) {
							throw new AssertionError("fantôme " + ghost.getName() + " dans un mur en "
							        + ghost.getPositionBlock() + " (statut " + ghost.getStatus() + ", direction "
							        + ghost.getDirection() + ")");
						}
					}
				}
			} catch (AssertionError | RuntimeException e) {
				var ladybug = game.model().getLadybug().getPositionBlock() + " fantômes "
				        + game.model().getGroupGhosts().getGhosts().stream()
				                .map(g -> g.getPositionBlock() + "/px" + g.getPosition() + "/dir" + g.getDirection())
				                .toList();
				return new Outcome(party, Math.max(0, level - FIRST_GENERATED_LEVEL), deaths, game.beatCount(),
				        "niveau " + level + " (Ladybug en " + ladybug + ") : " + e);
			}
			return new Outcome(party, levels, deaths, game.beatCount(), null);
		}
	}
}
