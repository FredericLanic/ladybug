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
 * fantôme humain sans vie est rendu à l'ordinateur ; la partie des fantômes
 * s'arrête quand tous les fantômes humains sont éliminés.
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
		var inputs = new PlayerInputs(mock(Ladybug.class), ghosts);

		assertThat(ghosts.getHumanGhosts()).containsExactly(fizz, blub);
		assertThat(inputs.ghost("Fizz")).containsSame(fizz.getPlayerInput());
		assertThat(inputs.ghost("Blub")).containsSame(blub.getPlayerInput());
		assertThat(inputs.ghost("Krok")).as("joué par l'ordinateur").isEmpty();
	}

	@Test
	@DisplayName("un fantôme humain éliminé est rendu à l'ordinateur, la partie continue")
	void anEliminatedHumanGhostGoesBackToTheComputer() {
		ghosts.setHumanPlayer(fizz);
		ghosts.setHumanPlayer(blub);
		fizz.setLeftLifes(0);

		ghosts.releaseEliminatedHumanGhosts();

		assertThat(fizz.isComputed()).isTrue();
		assertThat(ghosts.getHumanGhosts()).containsExactly(blub);
		assertThat(ghosts.allHumanGhostsEliminated()).isFalse();
	}

	@Test
	@DisplayName("le dernier fantôme humain éliminé termine la partie, sans être rendu")
	void theLastHumanGhostEndsTheGame() {
		ghosts.setHumanPlayer(fizz);
		fizz.setLeftLifes(0);

		ghosts.releaseEliminatedHumanGhosts();

		assertThat(fizz.isComputed()).as("comme avant l'étape 5").isFalse();
		assertThat(ghosts.allHumanGhostsEliminated()).isTrue();
	}

	@Test
	@DisplayName("deux fantômes humains éliminés au même battement : la partie s'arrête")
	void twoEliminatedAtOnceEndTheGame() {
		ghosts.setHumanPlayer(fizz);
		ghosts.setHumanPlayer(blub);
		fizz.setLeftLifes(0);
		blub.setLeftLifes(0);

		ghosts.releaseEliminatedHumanGhosts();

		assertThat(ghosts.allHumanGhostsEliminated()).isTrue();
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

	@Test
	@DisplayName("en solo, la partie des fantômes ne s'arrête jamais")
	void soloNeverEndsTheGhostsGame() {
		assertThat(ghosts.allHumanGhostsEliminated()).isFalse();
	}
}
