package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.testutil.Ghosts;

/** Les joueurs connectés (étape W2a) : choix d'un personnage. */
class ConnectedPlayersTest {
	private final Ladybug ladybug = new Ladybug();
	private final Ghost blinky = Ghosts.named("Blinky");
	private final Ghost pinky = Ghosts.named("Pinky");
	private final GhostsGroup ghosts = new GhostsGroup();
	private ConnectedPlayers players;

	@BeforeEach
	void setUp() {
		ghosts.setGhosts(List.of(blinky, pinky));
		players = new ConnectedPlayers(ghosts, new PlayerInputs(ladybug, ghosts), new Lobby(ghosts));
	}

	@Test
	void anAccountChoosesACharacterAndThenAnother() {
		assertThat(players.choose("anna", PlayerInputs.LADYBUG)).isTrue();
		assertThat(players.choose("anna", "Blinky")).isTrue();

		assertThat(players.characterOf("anna")).contains("Blinky");
		assertThat(players.choose("ben", PlayerInputs.LADYBUG)).isTrue();
		assertThat(players.humanGhosts()).containsExactly("Blinky");
	}

	@Test
	void aTakenOrUnknownCharacterIsRefusedAndThePreviousChoiceKept() {
		players.choose("anna", PlayerInputs.LADYBUG);
		players.choose("ben", "Blinky");

		assertThat(players.choose("ben", PlayerInputs.LADYBUG)).isFalse();
		assertThat(players.choose("ben", "Casper")).isFalse();
		assertThat(players.characterOf("ben")).contains("Blinky");
	}

	@Test
	void oneGhostStaysForTheComputer() {
		players.choose("anna", "Blinky");

		assertThat(players.choose("ben", "Pinky")).isFalse();
		assertThat(players.choose("anna", "Pinky")).isTrue();
	}

	@Test
	void leavingOrWatchingFreesTheCharacter() {
		players.choose("anna", PlayerInputs.LADYBUG);
		players.choose("ben", "Blinky");

		assertThat(players.choose("anna", null)).isTrue();
		players.leave("ben");

		assertThat(players.characterOf("anna")).isEmpty();
		assertThat(players.humanGhosts()).isEmpty();
	}

	@Test
	void theComputerTakesBackEveryGhostAndTheChoicesRemain() {
		players.choose("ben", "Blinky");
		ghosts.setHumanPlayer(blinky);

		players.releaseGhosts();

		assertThat(ghosts.getHumanGhosts()).isEmpty();
		assertThat(players.characterOf("ben")).contains("Blinky");
	}

	@Test
	void eachAccountReachesItsOwnCharacter() {
		players.choose("anna", PlayerInputs.LADYBUG);
		players.choose("ben", "Blinky");
		ghosts.setHumanPlayer(blinky);

		assertThat(players.inputOf("anna")).containsSame(ladybug.getPlayerInput());
		assertThat(players.inputOf("ben")).containsSame(blinky.getPlayerInput());
	}

	@Test
	void aSpectatorOrAGhostStillDrivenByTheComputerHasNoInput() {
		players.choose("ben", "Blinky");

		assertThat(players.inputOf("anna")).isEmpty();
		assertThat(players.inputOf("ben")).isEmpty();
	}
}
