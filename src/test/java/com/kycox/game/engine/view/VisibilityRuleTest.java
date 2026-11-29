package com.kycox.game.engine.view;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;

/**
 * Tests de {@link VisibilityRule} (étape 6.4) : ce que voit chaque observateur
 * en mode lampe. Une case = {@link GameMainConstants#BLOCK_SIZE} pixels.
 */
class VisibilityRuleTest {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	private static final Position LADYBUG = new Position(10 * BLOCK, 10 * BLOCK);

	private static VisibilityRule lampOn(Position... observers) {
		return new VisibilityRule(false, List.of(observers), Perception.STANDARD);
	}

	private static Position east(Position from, double blocks) {
		return new Position(from.x() + (int) (blocks * BLOCK), from.y());
	}

	@Test
	@DisplayName("Labyrinthe : une case est visible jusqu'à 3,5 cases de Ladybug, pas au-delà")
	void blockIsVisibleUpToLightRadius() {
		var rule = lampOn(LADYBUG);

		assertThat(rule.isBlockVisible(east(LADYBUG, 3.5))).isTrue();
		assertThat(rule.isBlockVisible(new Position(LADYBUG.x() + (int) (3.5 * BLOCK) + 1, LADYBUG.y()))).isFalse();
	}

	@Test
	@DisplayName("Fantôme de l'ordinateur : visible jusqu'à 4 cases de Ladybug, pas au-delà")
	void computedGhostIsVisibleUpToDetectRadius() {
		var rule = lampOn(LADYBUG);

		assertThat(rule.isGhostVisible(east(LADYBUG, 4), false)).isTrue();
		assertThat(rule.isGhostVisible(new Position(LADYBUG.x() + 4 * BLOCK + 1, LADYBUG.y()), false)).isFalse();
	}

	@Test
	@DisplayName("Un fantôme humain est toujours visible, même loin de Ladybug")
	void humanGhostIsAlwaysVisible() {
		var rule = lampOn(LADYBUG);

		assertThat(rule.isGhostVisible(east(LADYBUG, 20), true)).isTrue();
	}

	@Test
	@DisplayName("Un fantôme humain éclaire le labyrinthe et révèle les fantômes autour de lui")
	void humanGhostIsAnObserver() {
		var humanGhost = east(LADYBUG, 20);
		var rule = lampOn(LADYBUG, humanGhost);

		assertThat(rule.isBlockVisible(east(humanGhost, 3))).isTrue();
		assertThat(rule.isGhostVisible(east(humanGhost, 4), false)).isTrue();
		assertThat(rule.isGhostVisible(east(humanGhost, 6), false)).isFalse();
	}

	@Test
	@DisplayName("Sans mode lampe ou hors partie, tout est visible")
	void everythingIsVisibleWithoutLampMode() {
		var rule = new VisibilityRule(true, List.of(LADYBUG), Perception.STANDARD);

		assertThat(rule.isBlockVisible(east(LADYBUG, 30))).isTrue();
		assertThat(rule.isGhostVisible(east(LADYBUG, 30), false)).isTrue();
	}

	@Test
	@DisplayName("La perception se règle : un rayon plus grand voit plus loin")
	void perceptionIsConfigurable() {
		var farSighted = new VisibilityRule(false, List.of(LADYBUG), new Perception(6.0, 8.0, false));

		assertThat(farSighted.isBlockVisible(east(LADYBUG, 6))).isTrue();
		assertThat(farSighted.isGhostVisible(east(LADYBUG, 8), false)).isTrue();
		assertThat(farSighted.isGhostVisible(east(LADYBUG, 9), false)).isFalse();
	}

	private static GhostSnapshot ghost(Position position, boolean computed) {
		var ghost = mock(GhostSnapshot.class);
		when(ghost.position()).thenReturn(position);
		when(ghost.computed()).thenReturn(computed);
		return ghost;
	}

	private static GameSnapshot snapshot(boolean inGame, boolean litLampMode, GhostSnapshot... ghosts) {
		var ladybug = mock(LadybugSnapshot.class);
		when(ladybug.position()).thenReturn(LADYBUG);
		var snapshot = mock(GameSnapshot.class);
		when(snapshot.ladybug()).thenReturn(ladybug);
		when(snapshot.ghosts()).thenReturn(List.of(ghosts));
		when(snapshot.isInGame()).thenReturn(inGame);
		when(snapshot.litLampMode()).thenReturn(litLampMode);
		return snapshot;
	}

	@Test
	@DisplayName("Depuis un battement : Ladybug et les fantômes humains sont les observateurs, pas ceux de l'ordinateur")
	void ruleFromSnapshotObservesLadybugAndHumanGhosts() {
		var humanGhost = east(LADYBUG, 20);
		var computedGhost = east(LADYBUG, 40);
		var rule = VisibilityRule.of(snapshot(true, true, ghost(humanGhost, false), ghost(computedGhost, true)),
		        Perception.STANDARD);

		assertThat(rule.isBlockVisible(east(LADYBUG, 3))).isTrue();
		assertThat(rule.isBlockVisible(east(humanGhost, 3))).isTrue();
		assertThat(rule.isBlockVisible(east(computedGhost, 3))).isFalse();
	}

	@Test
	@DisplayName("Depuis un battement : tout est visible hors partie, ou sans mode lampe")
	void ruleFromSnapshotShowsEverythingOutsideTheLampMode() {
		var far = east(LADYBUG, 30);

		assertThat(VisibilityRule.of(snapshot(false, true), Perception.STANDARD).isBlockVisible(far)).isTrue();
		assertThat(VisibilityRule.of(snapshot(true, false), Perception.STANDARD).isBlockVisible(far)).isTrue();
		assertThat(VisibilityRule.of(snapshot(true, true), Perception.STANDARD).isBlockVisible(far)).isFalse();
	}
}
