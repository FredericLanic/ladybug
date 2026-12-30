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
package com.kycox.game.assembly;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.snapshot.GameSnapshot;

@Tag("integration")
class GameAssemblyTest {
	private static final int ENOUGH_BEATS = 2_000;

	@TempDir
	private Path directory;

	private final List<GameSnapshot> snapshots = new ArrayList<>();

	private AssembledGame assemble() {
		return GameAssembly.assemble(new AssemblySettings(directory, directory, key -> key,
		        (model, snapshot) -> snapshots.add(snapshot)));
	}

	private static void beatUntil(AssembledGame game, GameStatus expected) {
		var status = game.model().getCurrentProgramStatus();
		for (var beat = 0; beat < ENOUGH_BEATS && status.getGameStatus() != expected; beat++) {
			game.model().beat();
		}
		assertThat(status.getGameStatus()).isEqualTo(expected);
	}

	private static int levelOfANewGame(AssembledGame game) {
		beatUntil(game, GameStatus.PROGRAM_PRESENTATION);
		game.model().startGame();
		beatUntil(game, GameStatus.IN_GAME);
		return game.model().getCurrentProgramStatus().getNumLevel();
	}

	@Test
	@DisplayName("la partie assemblée est au départ, avec quatre fantômes et un seul Ladybug en jeu")
	void assembledGameIsReadyToStart() {
		var model = assemble().model();

		assertThat(model.getCurrentProgramStatus().getGameStatus()).isEqualTo(GameStatus.PROGRAM_START);
		assertThat(model.getGroupGhosts().getGhosts()).extracting("name").containsExactly("Zorg", "Krok", "Blub",
		        "Fizz");
		assertThat(model.getLadybugs().names()).containsExactly("Ladybug", "Paprika", "Pickle", "Bubulle");
		assertThat(model.getLadybugs().inPlay()).containsExactly(model.getLadybug());
	}

	@Test
	@DisplayName("le niveau 30 est le dernier : la partie ne peut pas commencer plus loin")
	void levelThirtyIsTheLastOne() {
		var model = assemble().model();

		assertThat(model.chooseSettings(false, 30, true)).isTrue();
		assertThat(model.chooseSettings(false, 31, true)).isFalse();
	}

	@Test
	@DisplayName("chaque battement envoie sa photo au destinataire donné")
	void everyBeatPublishesASnapshot() {
		var game = assemble();

		game.model().beat();
		game.model().beat();

		assertThat(snapshots).hasSize(2);
	}

	@Test
	@DisplayName("sans niveau sauvegardé, la partie commence au niveau 1 et crée la sauvegarde")
	void newGameWithoutASaveStartsAtLevelOne() {
		assertThat(levelOfANewGame(assemble())).isEqualTo(1);
		assertThat(directory.resolve("numLevel.txt")).exists();
	}

	@Test
	@DisplayName("une sauvegarde illisible est remplacée au départ d'une partie")
	void newGameReplacesAnUnreadableSave() throws IOException {
		var save = Files.writeString(directory.resolve("numLevel.txt"), "pas un nombre");

		assertThat(levelOfANewGame(assemble())).isEqualTo(1);
		assertThat(save).hasContent("0");
	}
}
