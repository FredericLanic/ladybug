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
package com.kycox.game.visibility;

import com.kycox.game.snapshot.Viewpoint;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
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
	@DisplayName("Labyrinthe : le rayon éclairé est de 3,5 cases, plus une demi-case pour partir du centre")
	void lightRadiusIsInPixels() {
		assertThat(lampOn(LADYBUG).lightRadiusInPixels()).isEqualTo(4.0 * BLOCK);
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

		assertThat(rule.observers()).containsExactly(LADYBUG, humanGhost);
		assertThat(rule.isGhostVisible(east(humanGhost, 4), false)).isTrue();
		assertThat(rule.isGhostVisible(east(humanGhost, 6), false)).isFalse();
	}

	@Test
	@DisplayName("Sans mode lampe ou hors partie, tout est visible")
	void everythingIsVisibleWithoutLampMode() {
		var rule = new VisibilityRule(true, List.of(LADYBUG), Perception.STANDARD);

		assertThat(rule.isEverythingVisible()).isTrue();
		assertThat(rule.isGhostVisible(east(LADYBUG, 30), false)).isTrue();
	}

	@Test
	@DisplayName("La perception se règle : un rayon plus grand voit plus loin")
	void perceptionIsConfigurable() {
		var farSighted = new VisibilityRule(false, List.of(LADYBUG), new Perception(6.0, 8.0, false));

		assertThat(farSighted.lightRadiusInPixels()).isEqualTo(6.5 * BLOCK);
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
		when(snapshot.viewpoint()).thenReturn(Viewpoint.LOCAL);
		when(snapshot.ladybugs()).thenReturn(List.of(ladybug));
		when(snapshot.ghosts()).thenReturn(List.of(ghosts));
		when(snapshot.isInGame()).thenReturn(inGame);
		when(snapshot.litLampMode()).thenReturn(litLampMode);
		return snapshot;
	}

	private static GameSnapshot levelStartingSnapshot(boolean litLampMode) {
		var snapshot = snapshot(false, litLampMode);
		when(snapshot.is(GameStatus.LEVEL_STARTING)).thenReturn(true);
		return snapshot;
	}

	@Test
	@DisplayName("Depuis un battement : Ladybug et les fantômes humains sont les observateurs, pas ceux de l'ordinateur")
	void ruleFromSnapshotObservesLadybugAndHumanGhosts() {
		var humanGhost = east(LADYBUG, 20);
		var computedGhost = east(LADYBUG, 40);
		var rule = VisibilityRule.of(snapshot(true, true, ghost(humanGhost, false), ghost(computedGhost, true)),
		        Perception.STANDARD);

		assertThat(rule.observers()).containsExactly(LADYBUG, humanGhost);
		assertThat(rule.observers()).doesNotContain(computedGhost);
	}

	@Test
	@DisplayName("Depuis un battement : le voile est déjà posé sur l'écran « Niveau I » en mode lampe")
	void ruleFromSnapshotVeilsTheLevelStartingScreen() {
		assertThat(VisibilityRule.of(levelStartingSnapshot(true), Perception.STANDARD).isEverythingVisible()).isFalse();
		assertThat(VisibilityRule.of(levelStartingSnapshot(false), Perception.STANDARD).isEverythingVisible()).isTrue();
	}

	@Test
	@DisplayName("Depuis un battement : tout est visible hors partie, ou sans mode lampe")
	void ruleFromSnapshotShowsEverythingOutsideTheLampMode() {
		assertThat(VisibilityRule.of(snapshot(false, true), Perception.STANDARD).isEverythingVisible()).isTrue();
		assertThat(VisibilityRule.of(snapshot(true, false), Perception.STANDARD).isEverythingVisible()).isTrue();
		assertThat(VisibilityRule.of(snapshot(true, true), Perception.STANDARD).isEverythingVisible()).isFalse();
	}

	@Test
	@DisplayName("En réseau : les lumières reçues remplacent celles qu'on calculerait")
	void theGivenLampsAreTheObservers() {
		var snapshot = snapshot(true, true);
		when(snapshot.viewpoint()).thenReturn(new Viewpoint.Remote("Pickle", List.of(east(LADYBUG, 5))));
		when(snapshot.ladybugs()).thenReturn(List.of());

		assertThat(VisibilityRule.of(snapshot, Perception.STANDARD).observers()).containsExactly(east(LADYBUG, 5));
	}

	@Test
	@DisplayName("Sans aucun Ladybug dans la photo, la règle ne plante pas")
	void noLadybugMeansNoObserver() {
		var snapshot = snapshot(true, true);
		when(snapshot.ladybugs()).thenReturn(List.of());

		assertThat(VisibilityRule.of(snapshot, Perception.STANDARD).observers()).isEmpty();
	}

	// --- plusieurs Ladybug ---

	private static LadybugSnapshot ladybugAt(Position position, LadybugStatus status) {
		var ladybug = mock(LadybugSnapshot.class);
		when(ladybug.position()).thenReturn(position);
		when(ladybug.status()).thenReturn(status);
		return ladybug;
	}

	private static VisibilityRule ruleOfTeam(LadybugSnapshot... ladybugs) {
		var snapshot = snapshot(true, true);
		when(snapshot.ladybugs()).thenReturn(List.of(ladybugs));
		return VisibilityRule.of(snapshot, Perception.STANDARD);
	}

	@Test
	@DisplayName("À plusieurs : chaque Ladybug en vie éclaire, agonie comprise")
	void everyLivingLadybugIsAnObserver() {
		var rule = ruleOfTeam(ladybugAt(LADYBUG, LadybugStatus.NORMAL),
		        ladybugAt(east(LADYBUG, 20), LadybugStatus.DYING));

		assertThat(rule.observers()).containsExactly(LADYBUG, east(LADYBUG, 20));
	}

	@Test
	@DisplayName("À plusieurs : un Ladybug sans vie n'éclaire plus")
	void aDeadLadybugHasNoLampAnyMore() {
		var rule = ruleOfTeam(ladybugAt(LADYBUG, LadybugStatus.DEAD),
		        ladybugAt(east(LADYBUG, 20), LadybugStatus.NORMAL));

		assertThat(rule.observers()).containsExactly(east(LADYBUG, 20));
	}

	@Test
	@DisplayName("Tous les Ladybug morts : le premier garde sa lampe")
	void theFirstLadybugKeepsItsLampWhenAllAreDead() {
		var rule = ruleOfTeam(ladybugAt(LADYBUG, LadybugStatus.DEAD),
		        ladybugAt(east(LADYBUG, 20), LadybugStatus.DEAD));

		assertThat(rule.observers()).containsExactly(LADYBUG);
	}

	// --- chemins cachés : une zone cachée ne se voit que de l'intérieur ---

	private static final Set<Position> ZONE = Set.of(new Position(3, 3), new Position(4, 3),
	        new Position(5, 3), new Position(6, 3), new Position(7, 3));

	private static Position pixelsOf(int x, int y) {
		return new Position(x * BLOCK, y * BLOCK);
	}

	@Test
	@DisplayName("Zone cachée : un personnage dedans en révèle une case autour de lui, pas plus")
	void anObserverInsideRevealsOneCellAround() {
		var revealed = lampOn(pixelsOf(5, 3)).revealedHiddenCells(ZONE);

		assertThat(revealed).containsExactlyInAnyOrder(new Position(4, 3), new Position(5, 3), new Position(6, 3));
	}

	@Test
	@DisplayName("Zone cachée : un personnage loin de la zone ne la révèle pas")
	void anObserverOutsideRevealsNothing() {
		assertThat(lampOn(pixelsOf(1, 1)).revealedHiddenCells(ZONE)).isEmpty();
		assertThat(lampOn(pixelsOf(1, 3)).revealedHiddenCells(ZONE)).isEmpty(); // la case avant la porte
	}

	@Test
	@DisplayName("Zone cachée : dans la case d'entrée (la porte), le personnage voit déjà le début du couloir")
	void anObserverInTheEntranceCellSeesTheStartOfTheZone() {
		var revealed = lampOn(pixelsOf(2, 3)).revealedHiddenCells(ZONE);

		assertThat(revealed).containsExactly(new Position(3, 3));
	}

	@Test
	@DisplayName("Zone cachée : sans mode lampe, elle reste cachée de l'extérieur")
	void hiddenZoneStaysHiddenWithoutLampMode() {
		var everythingVisible = new VisibilityRule(true, List.of(pixelsOf(1, 1)), Perception.STANDARD);

		assertThat(everythingVisible.revealedHiddenCells(ZONE)).isEmpty();
	}

	@Test
	@DisplayName("Zone cachée : un fantôme de l'ordinateur dedans n'est dessiné que si quelqu'un la révèle")
	void ghostInAnUnrevealedZoneIsNotDrawn() {
		var ghost = pixelsOf(5, 3);

		assertThat(lampOn(pixelsOf(1, 1)).isInsideUnrevealedHiddenZone(ghost, ZONE)).isTrue();
		assertThat(lampOn(pixelsOf(4, 3)).isInsideUnrevealedHiddenZone(ghost, ZONE)).isFalse();
		assertThat(lampOn(pixelsOf(1, 1)).isInsideUnrevealedHiddenZone(pixelsOf(1, 1), ZONE)).isFalse();
	}
}
