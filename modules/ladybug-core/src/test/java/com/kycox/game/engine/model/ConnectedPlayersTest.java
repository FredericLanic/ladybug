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
package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.testutil.Ghosts;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

/** Les joueurs connectés (étape W2a) : choix d'un personnage. */
class ConnectedPlayersTest {
	private final Ladybug ladybug = new Ladybug();
	private final Ladybug paprika = new Ladybug();
	private final Ghost krok = Ghosts.named("Krok");
	private final Ghost fizz = Ghosts.named("Fizz");
	private final GhostsGroup ghosts = new GhostsGroup();
	private ConnectedPlayers players;

	@BeforeEach
	void setUp() {
		paprika.setName("Paprika");
		ghosts.setGhosts(List.of(krok, fizz));
		var ladybugs = new LadybugsGroup(List.of(ladybug, paprika));
		players = new ConnectedPlayers(ghosts, ladybugs, new PlayerInputs(ladybugs, ghosts));
	}

	@Test
	void anAccountChoosesACharacterAndThenAnother() {
		assertThat(players.choose("anna", PlayerInputs.LADYBUG_NAME)).isTrue();
		assertThat(players.choose("anna", "Krok")).isTrue();

		assertThat(players.characterOf("anna")).contains("Krok");
		assertThat(players.choose("ben", PlayerInputs.LADYBUG_NAME)).isTrue();
		assertThat(players.humanGhosts()).containsExactly("Krok");
	}

	@Test
	void aTakenOrUnknownCharacterIsRefusedAndThePreviousChoiceKept() {
		players.choose("anna", PlayerInputs.LADYBUG_NAME);
		players.choose("ben", "Krok");

		assertThat(players.choose("ben", PlayerInputs.LADYBUG_NAME)).isFalse();
		assertThat(players.choose("ben", "Casper")).isFalse();
		assertThat(players.characterOf("ben")).contains("Krok");
	}

	@Test
	void oneGhostStaysForTheComputer() {
		players.choose("anna", "Krok");

		assertThat(players.choose("ben", "Fizz")).isFalse();
		assertThat(players.choose("anna", "Fizz")).isTrue();
	}

	@Test
	void atMostThreeGhostsAreHuman() {
		assertThat(players.maxHumanGhosts()).isEqualTo(1);

		ghosts.setGhosts(List.of(krok, fizz, Ghosts.named("Blub"), Ghosts.named("Zorg"), Ghosts.named("Casper")));

		assertThat(players.maxHumanGhosts()).isEqualTo(ConnectedPlayers.MAX_HUMAN_GHOSTS);
	}

	@Test
	void leavingOrWatchingFreesTheCharacter() {
		players.choose("anna", PlayerInputs.LADYBUG_NAME);
		players.choose("ben", "Krok");

		assertThat(players.choose("anna", null)).isTrue();
		players.leave("ben");

		assertThat(players.characterOf("anna")).isEmpty();
		assertThat(players.humanGhosts()).isEmpty();
	}

	@Test
	void theComputerTakesBackEveryGhostAndTheChoicesRemain() {
		players.choose("ben", "Krok");
		ghosts.setHumanPlayer(krok);

		players.releaseGhosts();

		assertThat(ghosts.getHumanGhosts()).isEmpty();
		assertThat(players.characterOf("ben")).contains("Krok");
	}

	@Test
	void eachAccountReachesItsOwnCharacter() {
		players.choose("anna", PlayerInputs.LADYBUG_NAME);
		players.choose("ben", "Krok");
		ghosts.setHumanPlayer(krok);

		assertThat(players.inputOf("anna")).containsSame(ladybug.getPlayerInput());
		assertThat(players.inputOf("ben")).containsSame(krok.getPlayerInput());
	}

	@Test
	void eachLadybugHasItsOwnInputBox() {
		players.choose("anna", "Paprika");
		players.choose("ben", PlayerInputs.LADYBUG_NAME);

		assertThat(players.inputOf("anna")).containsSame(paprika.getPlayerInput());
		assertThat(players.inputOf("ben")).containsSame(ladybug.getPlayerInput());
		assertThat(paprika.getPlayerInput()).isNotSameAs(ladybug.getPlayerInput());
	}

	@Test
	void aSpectatorOrAGhostStillDrivenByTheComputerHasNoInput() {
		players.choose("ben", "Krok");

		assertThat(players.inputOf("anna")).isEmpty();
		assertThat(players.inputOf("ben")).isEmpty();
	}

	@Test
	void anyLadybugInPlayIsAChoiceAndIsNotAGhost() {
		assertThat(players.isLadybug("Ladybug")).isTrue();
		assertThat(players.isLadybug("Paprika")).isTrue();
		assertThat(players.isLadybug("Krok")).isFalse();
		assertThat(players.isLadybug("Pickle")).isFalse();

		assertThat(players.choose("anna", "Paprika")).isTrue();
		assertThat(players.choose("ben", "Paprika")).isFalse();
		assertThat(players.choose("ben", "Pickle")).isFalse();
		assertThat(players.humanGhosts()).isEmpty();
	}

	@Test
	void aLadybugThatTheComputerPilotsIsNotAvailable() {
		paprika.setComputed(true);

		assertThat(players.choose("anna", "Paprika")).isFalse();
		assertThat(players.choose("anna", PlayerInputs.LADYBUG_NAME)).isTrue();

		paprika.setComputed(false);

		assertThat(players.choose("ben", "Paprika")).isTrue();
	}

	@Test
	void aGhostTakenOverIsKnown() {
		assertThat(players.isGhostTakenOver("Krok")).isFalse();

		krok.setTakenOver(true);

		assertThat(players.isGhostTakenOver("Krok")).isTrue();
		assertThat(players.isGhostTakenOver("Fizz")).isFalse();
		assertThat(players.isGhostTakenOver("Casper")).isFalse();
	}
}
