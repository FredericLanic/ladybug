package com.kycox.game.body.ghost;

import com.kycox.game.testutil.Ghosts;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.ghost.GhostBehaviour;
import com.kycox.game.engine.maze.Maze;
import com.kycox.game.constant.level.data.SecondGenerationLevel1;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/**
 * Tests des stratégies de déplacement (étape 6.1) : la case visée par chacune
 * et le lien avec l'ancienne propriété {@code behaviour}.
 */
class GhostMoveStrategyTest {
	private Maze maze;
	private Position ghostBlock;
	private Position ladybugBlock;
	private Position frontBlock;
	private Ladybug ladybug;

	@BeforeEach
	void setUp() {
		var level = new SecondGenerationLevel1();
		maze = LevelFixtures.mazeOf(level);
		ghostBlock = level.getInitLadybugBlockPos();
		var distances = LevelFixtures.distancesFrom(ghostBlock, maze);
		ladybugBlock = blockAtDistance(distances, 5);
		frontBlock = blockAtDistance(distances, 3);
		ladybug = mock(Ladybug.class);
		when(ladybug.getPositionBlock()).thenReturn(ladybugBlock);
		when(ladybug.getFrontPositionBlock(maze)).thenReturn(frontBlock);
	}

	private static Position blockAtDistance(java.util.Map<Position, Integer> distances, int distance) {
		return distances.entrySet().stream().filter(e -> e.getValue() == distance).map(java.util.Map.Entry::getKey)
		        .findFirst().orElseThrow();
	}

	private Ghost ghost() {
		var ghost = Ghosts.named("Pinky");
		ghost.setPosition(Utils.convertBlockPointToGraphicPoint(ghostBlock));
		ghost.setSpeedIndex(3);
		return ghost;
	}

	@Test
	@DisplayName("Poursuite : le fantôme vise la case de Ladybug")
	void chaseTargetsLadybug() {
		var ghost = ghost();

		new ChaseStrategy().move(ghost, ladybug, maze);

		assertThat(ghost.getTarget()).isEqualTo(ladybugBlock);
	}

	@Test
	@DisplayName("Embuscade : le fantôme vise la case devant Ladybug")
	void ambushTargetsTheBlockInFrontOfLadybug() {
		var ghost = ghost();

		new AmbushStrategy().move(ghost, ladybug, maze);

		assertThat(ghost.getTarget()).isEqualTo(frontBlock);
	}

	@Test
	@DisplayName("Errance : le fantôme n'a pas de cible mais avance")
	void wanderHasNoTargetButMoves() {
		var ghost = ghost();
		var before = ghost.getPosition();

		new WanderStrategy().move(ghost, ladybug, maze);

		assertThat(ghost.getTarget()).isNull();
		assertThat(ghost.getPosition()).isNotEqualTo(before);
	}

	@Test
	@DisplayName("L'ancienne propriété behaviour choisit la stratégie correspondante")
	void behaviourSelectsTheStrategy() {
		assertThat(GhostMoveStrategy.of(GhostBehaviour.AGGRESSIVE)).isInstanceOf(ChaseStrategy.class);
		assertThat(GhostMoveStrategy.of(GhostBehaviour.SMART)).isInstanceOf(AmbushStrategy.class);
		assertThat(GhostMoveStrategy.of(GhostBehaviour.CALM)).isInstanceOf(WanderStrategy.class);
	}
}
