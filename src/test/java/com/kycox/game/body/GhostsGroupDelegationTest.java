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
import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.engine.bodyaction.ghost.GhostActions;
import com.kycox.game.engine.maze.Maze;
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

	@BeforeEach
	void setUp() {
		when(computed.isComputed()).thenReturn(true);
		when(human.isComputed()).thenReturn(false);
		group.setGhosts(List.of(computed, human));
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
	@DisplayName("Nouvelle vie : seuls les fantômes humains sont concernés")
	void newLifeOnlyForHumanGhosts() {
		group.manageNewLifeUnComputedGhost();

		verify(human).manageNewLife();
		verify(computed, never()).manageNewLife();
	}

	@Test
	@DisplayName("Présentation : l'ordinateur se déplace, le fantôme humain avance sans ordre (POINT_ZERO)")
	void moveWithoutPlayerRequestsIgnoresHumanOrders() {
		var humanInput = mock(PlayerInput.class);
		when(human.getPlayerInput()).thenReturn(humanInput);
		when(humanInput.requested()).thenReturn(GameMainConstants.POINT_UP);

		group.moveWithoutPlayerRequests(ladybug, maze);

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

		group.updateSeetings(LEVEL, maze);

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
