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
package com.kycox.game.snapshot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.tools.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Photo de la partie : le Ladybug du joueur et la vue à la première personne")
class GameSnapshotTest {

	private static final Position ORIGIN = new Position(0, 0);

	@Test
	@DisplayName("le Ladybug suivi est celui du joueur, même placé après un Ladybug de l'ordinateur")
	void followsTheHumanLadybug() {
		var photo = photo(List.of(computed("Ladybug"), human("Pickle", LadybugStatus.NORMAL)));

		assertThat(photo.playerLadybug().name()).isEqualTo("Pickle");
	}

	@Test
	@DisplayName("un joueur mort laisse la place à un joueur encore en jeu")
	void prefersAHumanStillInPlay() {
		var photo = photo(List.of(human("Ladybug", LadybugStatus.DEAD), human("Pickle", LadybugStatus.NORMAL)));

		assertThat(photo.playerLadybug().name()).isEqualTo("Pickle");
	}

	@Test
	@DisplayName("tous les joueurs morts : le premier d'entre eux ; aucun joueur : le premier du groupe")
	void fallsBackToTheFirst() {
		assertThat(photo(List.of(computed("Ladybug"), human("Pickle", LadybugStatus.DEAD))).playerLadybug().name())
		        .isEqualTo("Pickle");
		assertThat(photo(List.of(computed("Ladybug"), computed("Pickle"))).playerLadybug().name())
		        .isEqualTo("Ladybug");
	}

	@Test
	@DisplayName("un joueur seul sur un Ladybug a droit à la première personne")
	void aLonePlayerMayUseTheFirstPersonView() {
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL))).allowsFirstPersonView()).isTrue();
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL), computed("Pickle")), ghost(true))
		        .allowsFirstPersonView()).isTrue();
	}

	@Test
	@DisplayName("deux joueurs, ou un joueur sur un fantôme : vue du dessus seulement")
	void otherGamesStayInTheTopView() {
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL), human("Pickle", LadybugStatus.NORMAL)))
		        .allowsFirstPersonView()).isFalse();
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL)), ghost(false)).allowsFirstPersonView())
		        .isFalse();
		assertThat(photo(List.of(computed("Ladybug")), ghost(false)).allowsFirstPersonView()).isFalse();
	}

	private static GameSnapshot photo(List<LadybugSnapshot> ladybugs, GhostSnapshot... ghosts) {
		return new GameSnapshot(GameStatus.IN_GAME, 1, 0, 1, ladybugs, Arrays.asList(ghosts),
		        new MazeSnapshot(0, 0, 0, List.of()), false, LevelRendering.getDefaultLevelRendering(), List.of(),
		        List.of());
	}

	private static LadybugSnapshot human(String name, LadybugStatus status) {
		return ladybug(name, status, true);
	}

	private static LadybugSnapshot computed(String name) {
		// en partie, les vies d'un Ladybug de l'ordinateur ne comptent pas face à un joueur
		return ladybug(name, LadybugStatus.NORMAL, false);
	}

	private static LadybugSnapshot ladybug(String name, LadybugStatus status, boolean countsLives) {
		return new LadybugSnapshot(name, LadybugColor.BLUE, ORIGIN, ORIGIN, ORIGIN,
		        status, 3, false, 0, false, false, 0, false, countsLives);
	}

	private static GhostSnapshot ghost(boolean computed) {
		return new GhostSnapshot("Krok", GhostColor.RED, ORIGIN, ORIGIN, ORIGIN, GhostStatus.NORMAL, computed, 3,
		        false, false, false, 0, null, 0, null);
	}
}
