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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.body.action.ghost.GhostActions;
import com.kycox.game.maze.Maze;
import com.kycox.game.input.PlayerInput;
import com.kycox.game.tools.Position;

/**
 * Tests de {@link GhostsGroup} : à qui le groupe confie-t-il chaque ordre ?
 * <p>
 * Le groupe ne fait que distribuer des ordres aux fantômes (humains ou
 * ordinateur, mangés ou non). Les fantômes sont donc des « mocks » : on vérifie
 * qui reçoit l'ordre, et surtout qui ne le reçoit pas.
 */
class GhostsGroupDelegationTest {
	private static final int LEVEL = 3;

	private final Ghost computed = mock(Ghost.class);
	private final Ghost human = mock(Ghost.class);
	private final GhostsGroup group = new GhostsGroup();
	private final Ladybug ladybug = mock(Ladybug.class);
	private final Maze maze = mock(Maze.class);
	private LadybugsGroup ladybugs;

	@BeforeEach
	void setUp() {
		when(computed.isComputed()).thenReturn(true);
		when(human.isComputed()).thenReturn(false);
		group.setGhosts(List.of(computed, human));
		ladybugs = new LadybugsGroup(List.of(ladybug));
	}

	@Test
	@DisplayName("Vitesse de départ : seuls les fantômes de l'ordinateur la reçoivent")
	void initSpeedsOnlyForComputedGhosts() {
		group.setInitSpeedsComputedGhost(LEVEL);

		verify(computed).setInitSpeed(LEVEL);
		verify(human, never()).setInitSpeed(LEVEL);
	}

	@Test
	@DisplayName("Vitesse de départ de la présentation : tous les fantômes la reçoivent")
	void initSpeedsForPresentationConcernsEveryone() {
		group.setInitSpeedsForPresentation(LEVEL);

		verify(computed).setInitSpeed(LEVEL);
		verify(human).setInitSpeed(LEVEL);
	}

	@Test
	@DisplayName("Début de niveau : statut normal, niveau, vitesse des fantômes ordinateur, retour au point de départ")
	void startLevelPreparesTheGhosts() {
		var revivorPosition = new Position(112, 112);
		when(maze.getRevivorGhostPos()).thenReturn(revivorPosition);

		group.setStartLevel(LEVEL, maze);

		verify(computed).setStatus(GhostStatus.NORMAL);
		verify(human).setStatus(GhostStatus.NORMAL);
		verify(computed).setNumLevel(LEVEL);
		verify(human).setNumLevel(LEVEL);
		verify(computed).setInitSpeed(LEVEL);
		verify(human, never()).setInitSpeed(LEVEL);
		verify(computed).setPosition(revivorPosition);
		verify(human).setPosition(revivorPosition);
	}

	@Test
	@DisplayName("Une vie de plus pour les seuls fantômes qui viennent d'attraper un Ladybug, d'un joueur")
	void onlyTheCatchersGainALife() {
		var caught = new GhostActions();
		caught.setEatLadybug(true);
		when(computed.getGhostActions()).thenReturn(caught);
		when(computed.countsLives()).thenReturn(true);
		when(human.getGhostActions()).thenReturn(new GhostActions());

		group.catchersGainALife();

		verify(computed).gainsALife();
		verify(human, never()).gainsALife();
	}

	@Test
	@DisplayName("Le demi-tour entre deux cases n'est permis qu'à plusieurs Ladybug, en jeu comme à la présentation")
	void turningBackIsAllowedOnlyWithSeveralLadybugs() {
		var humanInput = mock(PlayerInput.class);
		when(human.getPlayerInput()).thenReturn(humanInput);
		when(humanInput.requested()).thenReturn(GameMainConstants.POINT_UP);

		group.move(ladybugs, maze);
		verify(computed).setTurningBackBetweenCells(false);
		verify(human).setTurningBackBetweenCells(false);

		var several = new LadybugsGroup(List.of(ladybug, mock(Ladybug.class)));
		group.move(several, maze);
		group.moveWithoutPlayerRequests(several, maze);
		verify(computed, org.mockito.Mockito.times(2)).setTurningBackBetweenCells(true);

		group.moveWithoutPlayerRequests(ladybugs, maze);
		verify(computed, org.mockito.Mockito.times(2)).setTurningBackBetweenCells(false);
	}

	@Test
	@DisplayName("Présentation : l'ordinateur se déplace, le fantôme humain avance sans ordre (POINT_ZERO)")
	void moveWithoutPlayerRequestsIgnoresHumanOrders() {
		var humanInput = mock(PlayerInput.class);
		when(human.getPlayerInput()).thenReturn(humanInput);
		when(humanInput.requested()).thenReturn(GameMainConstants.POINT_UP);

		group.moveWithoutPlayerRequests(ladybugs, maze);

		verify(computed).moveComputedGhost(ladybug, maze);
		verify(human, never()).moveComputedGhost(ladybug, maze);
		verify(human).moveGhostUser(ladybug, maze, GameMainConstants.POINT_ZERO);
		verify(computed, never()).moveGhostUser(ladybug, maze, GameMainConstants.POINT_ZERO);
	}

	@Test
	@DisplayName("Contact avec Ladybug : le fantôme mangé est réglé et perd une vie, les autres non")
	void eatenGhostIsSettledAndLosesALife() {
		givenActions(computed, true);
		givenActions(human, false);

		group.updateSettings(LEVEL, maze);

		verify(computed).setSettingAfterBeEaten(LEVEL);
		verify(computed).lostsALife();
		verify(human, never()).setSettingAfterBeEaten(LEVEL);
		verify(human, never()).lostsALife();
	}

	/** Un fantôme dont les actions disent s'il vient d'être mangé par Ladybug. */
	private static void givenActions(Ghost ghost, boolean eatenByLadybug) {
		var actions = mock(GhostActions.class);
		when(actions.isEatenByLadybug()).thenReturn(eatenByLadybug);
		when(ghost.getGhostActions()).thenReturn(actions);
	}
}
