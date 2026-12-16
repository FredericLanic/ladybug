/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.testutil.GameDriver;
import com.kycox.game.tools.Position;

/**
 * Tests de {@link GameSnapshotFactory} : la photo de la partie reprend bien le
 * modèle, et personne ne peut la modifier (étape 4.6).
 */
@Tag("integration")
class GameSnapshotFactoryTest {
	@TempDir
	Path saveDirectory;

	private GameDriver game;

	@BeforeEach
	void startGame() {
		game = GameDriver.start(42, saveDirectory);
		game.beatsUntil(GameStatus.PROGRAM_PRESENTATION, 200);
		game.keys().startGame();
		game.keys().initializeLevelNumAndStartGame(true);
		game.beatsUntil(GameStatus.IN_GAME, 500);
	}

	@AfterEach
	void closeGame() {
		game.close();
	}

	@Test
	@DisplayName("la photo reprend le statut, le score, Ladybug et les fantômes du modèle")
	void theSnapshotMirrorsTheModel() {
		var model = game.model();
		var snapshot = GameSnapshotFactory.of(model);

		assertThat(snapshot.status()).isEqualTo(GameStatus.IN_GAME);
		assertThat(snapshot.isInGame()).isTrue();
		assertThat(snapshot.numLevel()).isEqualTo(model.getCurrentProgramStatus().getNumLevel());
		assertThat(snapshot.score()).isEqualTo(model.getGameScore().getScore());
		assertThat(snapshot.ladybug().position()).isEqualTo(model.getLadybug().getPosition());
		assertThat(snapshot.ladybug().leftLifes()).isEqualTo(model.getLadybug().getLeftLifes());
		assertThat(snapshot.ghosts()).extracting(g -> g.name())
		        .containsExactlyElementsOf(model.getGroupGhosts().getGhosts().stream().map(g -> g.getName()).toList());
		assertThat(snapshot.litLampMode()).isEqualTo(model.getLevelState().isLitLampMode());
		assertThat(snapshot.levelRendering()).isEqualTo(model.getLevelState().getLevelRendering());
	}

	@Test
	@DisplayName("chaque case de la photo est la case du labyrinthe à la même position")
	void everyCellMatchesTheMaze() {
		var maze = game.model().getMaze();
		var snapshot = GameSnapshotFactory.of(game.model()).maze();

		assertThat(snapshot.layoutVersion()).isEqualTo(maze.getLayoutVersion());
		assertThat(snapshot.cells()).hasSize(snapshot.nbrBlocksByLine() * snapshot.nbrLines());
		for (var y = 0; y < snapshot.nbrLines(); y++) {
			for (var x = 0; x < snapshot.nbrBlocksByLine(); x++) {
				var position = new Position(x, y);
				var cell = snapshot.cellAt(position);
				var block = maze.getScreenBlock(position);
				assertThat(cell.coordinate()).isEqualTo(position);
				assertThat(cell.point()).isEqualTo(block.isPoint());
				assertThat(cell.notAccessible()).isEqualTo(block.isNotAccessible());
				assertThat(cell.borderLeft()).isEqualTo(block.isBorderLeft());
				assertThat(cell.borderDown()).isEqualTo(block.isBorderDown());
			}
		}
		assertThat(snapshot.cellAt(new Position(-1, 0))).isNull();
		assertThat(snapshot.cellAt(new Position(0, snapshot.nbrLines()))).isNull();
	}

	@Test
	@DisplayName("la photo ne bouge plus quand le jeu continue, et ses listes ne se modifient pas")
	void theSnapshotIsFrozen() {
		var snapshot = GameSnapshotFactory.of(game.model());
		var ladybugBefore = snapshot.ladybug();
		var cellsBefore = snapshot.maze().cells();

		game.beats(100);

		assertThat(snapshot.ladybug()).isSameAs(ladybugBefore);
		assertThat(snapshot.maze().cells()).isSameAs(cellsBefore);
		assertThatThrownBy(() -> snapshot.ghosts().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> snapshot.maze().cells().clear()).isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	@DisplayName("en solo, aucun fantôme n'est joué par un humain")
	void noHumanGhostInSoloMode() {
		var snapshot = GameSnapshotFactory.of(game.model());
		assertThat(snapshot.humanGhosts()).isEmpty();
		assertThat(snapshot.nbrPlayers()).isEqualTo(1);
	}

	/** Le salon (20.3) arrive dans la photo : c'est elle que l'écran du salon lira. */
	@Test
	void theLobbyIsInTheSnapshot() {
		var lobby = game.bean(Lobby.class);
		lobby.apply(new LobbyCommand.MoveRow(1));
		lobby.apply(new LobbyCommand.ChangeValue(1)); // ligne 2 : le premier fantôme du XML, ZQSD
		var firstGhost = game.model().getGroupGhosts().getGhosts().get(0).getName();

		var snapshot = GameSnapshotFactory.of(game.model());

		assertThat(snapshot.lobby().rows()).hasSize(4); // Cox et 3 fantômes au plus (C52)
		assertThat(snapshot.lobby().rows().subList(0, 2)).containsExactly(
		        new com.kycox.game.snapshot.LobbySnapshot.RowSnapshot("Ladybug", "KEYBOARD_ARROWS", false),
		        new com.kycox.game.snapshot.LobbySnapshot.RowSnapshot(firstGhost, "KEYBOARD_ZQSD", false));
		assertThat(snapshot.lobby().activeRow()).isEqualTo(1);
		assertThat(snapshot.lobby().ready()).isTrue();
	}

	@Test
	@DisplayName("la photo donne les vies de chaque fantôme joué par un humain, dans l'ordre du groupe")
	void everyHumanGhostKeepsItsOwnLives() {
		var group = game.model().getGroupGhosts();
		var first = group.getGhosts().get(0);
		var third = group.getGhosts().get(2);
		group.setHumanPlayer(first);
		group.setHumanPlayer(third);
		first.setLeftLifes(2);
		third.setLeftLifes(1);
		var humans = GameSnapshotFactory.of(game.model()).humanGhosts();
		assertThat(humans).extracting(GhostSnapshot::name, GhostSnapshot::leftLifes)
		        .containsExactly(tuple(first.getName(), 2), tuple(third.getName(), 1));
	}
}
