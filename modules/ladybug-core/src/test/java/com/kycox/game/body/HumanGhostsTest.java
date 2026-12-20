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
package com.kycox.game.body;

import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.tools.GameMainConstants;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.engine.model.PlayerInputs;

/**
 * Plusieurs fantômes joués par des humains (étape 5.3) et la règle C50 : un
 * fantôme humain sans vie est repris par l'ordinateur (le dernier aussi) et
 * revient à son joueur s'il regagne une vie ; la partie continue.
 */
class HumanGhostsTest {
	private final Ghost krok = Ghosts.named("Krok");
	private final Ghost fizz = Ghosts.named("Fizz");
	private final Ghost blub = Ghosts.named("Blub");
	private final GhostsGroup ghosts = new GhostsGroup();

	@BeforeEach
	void setUp() {
		krok.setColor(GhostColor.RED);
		fizz.setColor(GhostColor.PINK);
		blub.setColor(GhostColor.CYAN);
		ghosts.setGhosts(List.of(krok, fizz, blub));
		ghosts.setAllComputed();
		ghosts.setLeftLifes(3);
	}

	@Test
	@DisplayName("deux fantômes humains, chacun avec sa boîte aux lettres")
	void twoHumanGhostsHaveTheirOwnInputs() {
		ghosts.setHumanPlayer(fizz);
		ghosts.setHumanPlayer(blub);
		var inputs = new PlayerInputs(new LadybugsGroup(List.of(new Ladybug())), ghosts);

		assertThat(ghosts.getHumanGhosts()).containsExactly(fizz, blub);
		assertThat(inputs.ghost("Fizz")).containsSame(fizz.getPlayerInput());
		assertThat(inputs.ghost("Blub")).containsSame(blub.getPlayerInput());
		assertThat(inputs.ghost("Krok")).as("joué par l'ordinateur").isEmpty();
	}

	@Test
	@DisplayName("un fantôme humain sans vie est repris par l'ordinateur, la partie continue")
	void anEliminatedHumanGhostGoesBackToTheComputer() {
		ghosts.setHumanPlayer(fizz);
		ghosts.setHumanPlayer(blub);
		fizz.setLeftLifes(0);

		var released = ghosts.releaseEliminatedHumanGhosts();

		assertThat(released).containsExactly(fizz);
		assertThat(fizz.isComputed()).isTrue();
		assertThat(fizz.isTakenOver()).isTrue();
		assertThat(ghosts.getHumanGhosts()).containsExactly(blub);
	}

	@Test
	@DisplayName("le dernier fantôme humain sans vie est repris lui aussi : la partie continue")
	void theLastHumanGhostIsTakenOverToo() {
		ghosts.setHumanPlayer(fizz);
		fizz.setLeftLifes(0);

		ghosts.releaseEliminatedHumanGhosts();

		assertThat(fizz.isComputed()).isTrue();
		assertThat(fizz.isTakenOver()).isTrue();
		assertThat(ghosts.getHumanGhosts()).isEmpty();
	}

	@Test
	@DisplayName("deux fantômes humains sans vie au même battement sont repris ensemble")
	void twoEliminatedAtOnceAreTakenOverTogether() {
		ghosts.setHumanPlayer(fizz);
		ghosts.setHumanPlayer(blub);
		fizz.setLeftLifes(0);
		blub.setLeftLifes(0);

		var released = ghosts.releaseEliminatedHumanGhosts();

		assertThat(released).containsExactly(fizz, blub);
	}

	@Test
	@DisplayName("un fantôme repris qui regagne une vie revient à son joueur, boîte aux lettres vidée")
	void aTakenOverGhostThatGainsALifeReturnsToItsPlayer() {
		ghosts.setHumanPlayer(fizz);
		fizz.setLeftLifes(0);
		ghosts.releaseEliminatedHumanGhosts();
		fizz.getPlayerInput().request(GameMainConstants.POINT_LEFT);
		fizz.gainsALife();

		var returned = ghosts.returnRecoveredGhostsToTheirPlayers();

		assertThat(returned).containsExactly(fizz);
		assertThat(fizz.isComputed()).isFalse();
		assertThat(fizz.isTakenOver()).isFalse();
		assertThat(fizz.getPlayerInput().requested()).isEqualTo(GameMainConstants.POINT_ZERO);
	}

	@Test
	@DisplayName("un fantôme repris reste à l'ordinateur tant qu'il n'a pas de vie")
	void aTakenOverGhostWithoutLifeStaysWithTheComputer() {
		ghosts.setHumanPlayer(fizz);
		fizz.setLeftLifes(0);
		ghosts.releaseEliminatedHumanGhosts();

		assertThat(ghosts.returnRecoveredGhostsToTheirPlayers()).isEmpty();
		assertThat(fizz.isComputed()).isTrue();
		// repris par l'ordinateur, il reste celui de son joueur
		assertThat(fizz.countsLives()).isTrue();
	}

	@Test
	@DisplayName("un fantôme qui n'a jamais eu de joueur ne revient à personne, même avec des vies")
	void aGhostThatNeverHadAPlayerStaysWithTheComputer() {
		assertThat(ghosts.returnRecoveredGhostsToTheirPlayers()).isEmpty();
		assertThat(krok.isComputed()).isTrue();
	}

	@Test
	@DisplayName("le joueur parti, son fantôme repris ne lui est plus rendu")
	void aGhostWhosePlayerLeftIsNotReturned() {
		ghosts.setHumanPlayer(fizz);
		fizz.setLeftLifes(0);
		ghosts.releaseEliminatedHumanGhosts();

		ghosts.giveBackToComputer("Fizz");
		fizz.gainsALife();

		assertThat(fizz.isTakenOver()).isFalse();
		assertThat(ghosts.returnRecoveredGhostsToTheirPlayers()).isEmpty();
		assertThat(fizz.isComputed()).isTrue();
	}

	@Test
	@DisplayName("un fantôme de joueur gagne une vie en attrapant un Ladybug, sans plafond ; pas ceux de l'ordinateur")
	void aCatcherGainsALifeWithoutCeiling() {
		ghosts.setHumanPlayer(fizz);
		fizz.setLeftLifes(9);
		fizz.getGhostActions().setEatLadybug(true);
		krok.getGhostActions().setEatLadybug(true);

		ghosts.catchersGainALife();

		assertThat(fizz.getLeftLifes()).isEqualTo(10);
		assertThat(krok.getLeftLifes()).isEqualTo(3);
		assertThat(fizz.countsLives()).isTrue();
		assertThat(krok.countsLives()).isFalse();
		assertThat(blub.getLeftLifes()).isEqualTo(3);
	}

	@Test
	@DisplayName("le tirage d'une couleur désigne le premier fantôme de cette couleur, et lui seul (5.4)")
	void theDrawnColorDesignatesOneGhost() {
		var secondRed = Ghosts.named("Krok");
		secondRed.setColor(GhostColor.RED);
		ghosts.setGhosts(List.of(krok, fizz, blub, secondRed));
		ghosts.setAllComputed();

		ghosts.chooseHumanGhost(GhostColor.RED).ifPresent(ghosts::setHumanPlayer);

		assertThat(ghosts.getHumanGhosts()).containsExactly(krok);
	}

	@Test
	@DisplayName("une couleur absente du XML donne quand même un fantôme humain (avant : aucun)")
	void aMissingColorStillGivesAHumanGhost() {
		assertThat(ghosts.chooseHumanGhost(GhostColor.ORANGE)).isPresent();
	}
}
