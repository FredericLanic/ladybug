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
package com.kycox.game.body.ghost;

import static com.kycox.game.tools.GameMainConstants.POINT_DOWN;
import static com.kycox.game.tools.GameMainConstants.POINT_LEFT;
import static com.kycox.game.tools.GameMainConstants.POINT_RIGHT;
import static com.kycox.game.tools.GameMainConstants.POINT_UP;
import static com.kycox.game.tools.GameMainConstants.POINT_ZERO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.ghost.GhostBehaviour;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.maze.Border;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.GameRandom;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;
import com.kycox.game.tools.maths.GhostSensitiveBehaviour;
import com.kycox.game.tools.maths.SpeedFunction;

/**
 * Les règles d'un fantôme : le contact avec Ladybug, l'errance, le joueur
 * humain, la vitesse et la mort. La chasse et la fuite sont dans
 * {@link GhostMovementTest}.
 */
class GhostRulesTest {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** Graine des tests de carrefour : les tirages qui suivent sont bien répartis. */
	private static final long CROSSROADS_SEED = 20261219L;

	private final Ghost ghost = Ghosts.named("Krok");
	private final Maze maze = mock(Maze.class);
	private final Ladybug ladybug = mock(Ladybug.class);
	private final Position onABlock = new Position(2 * BLOCK, 3 * BLOCK);

	@BeforeEach
	void setUp() {
		ghost.setPosition(onABlock);
		ghost.setSpeedIndex(3);
		ghost.setSensitiveBehaviour(mock(GhostSensitiveBehaviour.class));
		when(ladybug.isAllowedToDoActions()).thenReturn(true);
	}

	private ScreenBlock currentBlock(Border... borders) {
		var set = EnumSet.noneOf(Border.class);
		for (var border : borders) {
			set.add(border);
		}
		var block = new ScreenBlock(0, set);
		when(maze.getScreenBlock(any())).thenReturn(block);
		return block;
	}

	private void ladybugAt(int offsetX) {
		var position = new Position(onABlock.x() + offsetX, onABlock.y());
		when(ladybug.getPosition()).thenReturn(position);
		when(ladybug.getPositionBlock()).thenReturn(new Position(position.x() / BLOCK, position.y() / BLOCK));
	}

	private Position after(Position direction) {
		return new Position(onABlock.x() + direction.x() * ghost.getSpeed(),
		        onABlock.y() + direction.y() * ghost.getSpeed());
	}

	// --- contact avec Ladybug

	@Test
	@DisplayName("à moins d'une demi-case, un fantôme normal mange Ladybug")
	void aCloseNormalGhostEatsLadybug() {
		currentBlock();
		ladybugAt(BLOCK / 2 - 1);

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.getGhostActions().isEatLadybug()).isTrue();
		assertThat(ghost.getGhostActions().isEatenByLadybug()).isFalse();
		assertThat(ghost.getGhostActions().getPosition()).isEqualTo(onABlock);
	}

	@Test
	@DisplayName("à une demi-case tout juste, il ne se passe rien")
	void halfABlockAwayNothingHappens() {
		currentBlock();
		ladybugAt(BLOCK / 2);

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.getGhostActions().isEatLadybug()).isFalse();
		assertThat(ghost.getGhostActions().isEatenByLadybug()).isFalse();
	}

	@ParameterizedTest
	@EnumSource(names = { "SCARED", "FLASH" })
	@DisplayName("effrayé ou clignotant, c'est lui qui est mangé")
	void aScaredGhostIsEaten(GhostStatus status) {
		currentBlock();
		ladybugAt(0);
		ghost.setStatus(status);

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.getGhostActions().isEatenByLadybug()).isTrue();
		assertThat(ghost.getGhostActions().isEatLadybug()).isFalse();
	}

	@ParameterizedTest
	@EnumSource(names = { "DYING", "REGENERATED" })
	@DisplayName("mangé ou tout juste régénéré, il ne touche plus Ladybug")
	void aGhostOutOfPlayTouchesNobody(GhostStatus status) {
		currentBlock();
		ladybugAt(0);
		ghost.setStatus(status);

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.getGhostActions().isEatenByLadybug()).isFalse();
		assertThat(ghost.getGhostActions().isEatLadybug()).isFalse();
	}

	@Test
	@DisplayName("une Ladybug qui meurt ne peut plus être mangée une deuxième fois")
	void aDyingLadybugCannotBeTouched() {
		currentBlock();
		ladybugAt(0);
		when(ladybug.isAllowedToDoActions()).thenReturn(false);

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.getGhostActions().isEatLadybug()).isFalse();
	}

	@Test
	@DisplayName("sur un téléporteur, le fantôme demande à être téléporté")
	void aTeleportBlockAsksForATeleportation() {
		currentBlock().addTeleportation(new Position(9, 9));
		ladybugAt(10 * BLOCK);

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.isToBeTeleported()).isTrue();
	}

	@Test
	@DisplayName("entre deux cases, pas de téléportation")
	void noTeleportationBetweenTwoBlocks() {
		currentBlock().addTeleportation(new Position(9, 9));
		ladybugAt(10 * BLOCK);
		ghost.setPosition(new Position(onABlock.x() + 4, onABlock.y()));

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.isToBeTeleported()).isFalse();
	}

	// --- errance

	@ParameterizedTest(name = "couloir, vers ({0},{1})")
	@CsvSource({ "1, 0", "-1, 0", "0, 1", "0, -1" })
	@DisplayName("dans un couloir, il continue tout droit sans faire demi-tour")
	void inACorridorItKeepsGoing(int dx, int dy) {
		if (dy == 0) {
			currentBlock(Border.UP, Border.DOWN);
		} else {
			currentBlock(Border.LEFT, Border.RIGHT);
		}
		var direction = new Position(dx, dy);
		ghost.setDirection(direction);

		ghost.defaultMoving(maze);

		assertThat(ghost.getDirection()).isEqualTo(direction);
		assertThat(ghost.getPosition()).isEqualTo(after(direction));
		assertThat(ghost.getMoveStyle()).isEqualTo(Ghost.MoveStyle.MOVE_DEFAULT);
	}

	@Test
	@DisplayName("au fond d'un cul-de-sac, il fait demi-tour")
	void inADeadEndItTurnsBack() {
		currentBlock(Border.LEFT, Border.UP, Border.RIGHT);
		ghost.setDirection(POINT_UP);

		ghost.defaultMoving(maze);

		assertThat(ghost.getDirection()).isEqualTo(POINT_DOWN);
		assertThat(ghost.getPosition()).isEqualTo(after(POINT_DOWN));
	}

	@Test
	@DisplayName("enfermé entre quatre murs, il ne bouge pas")
	void aWalledInGhostStaysStill() {
		currentBlock(Border.LEFT, Border.UP, Border.RIGHT, Border.DOWN);
		ghost.setDirection(POINT_RIGHT);

		ghost.defaultMoving(maze);

		assertThat(ghost.getDirection()).isEqualTo(POINT_ZERO);
		assertThat(ghost.getPosition()).isEqualTo(onABlock);
	}

	@Test
	@DisplayName("à un carrefour, il tire une sortie au sort, sans faire demi-tour")
	void atACrossroadsItDrawsAnExitWithoutTurningBack() {
		assertDrawsAmong(POINT_RIGHT, List.of(POINT_UP, POINT_RIGHT, POINT_DOWN));
	}

	@Test
	@DisplayName("immobile à un carrefour, il tire une sortie au sort parmi les quatre")
	void standingStillAtACrossroadsItDrawsAmongTheFourExits() {
		assertDrawsAmong(POINT_ZERO, List.of(POINT_LEFT, POINT_UP, POINT_RIGHT, POINT_DOWN));
	}

	/**
	 * Fait errer le fantôme 50 fois à partir du même carrefour, avec une graine
	 * fixe, et compare chaque sortie à un tirage refait à part : un seul tirage
	 * parmi les sorties, dans l'ordre gauche, haut, droite, bas. Cet ordre fixe
	 * les parties rejouées avec une graine ({@link GameRandom}).
	 */
	private void assertDrawsAmong(Position direction, List<Position> exits) {
		currentBlock();
		var previousSeed = GameRandom.getSeed();
		var draws = new Random(CROSSROADS_SEED);
		GameRandom.reseed(CROSSROADS_SEED);
		try {
			for (var turn = 0; turn < 50; turn++) {
				ghost.setPosition(onABlock);
				ghost.setDirection(direction);

				ghost.defaultMoving(maze);

				var expected = exits.get(draws.nextInt(exits.size()));
				assertThat(ghost.getDirection()).as("tirage %d", turn).isEqualTo(expected);
				assertThat(ghost.getPosition()).isEqualTo(after(expected));
			}
		} finally {
			GameRandom.reseed(previousSeed);
		}
	}

	@Test
	@DisplayName("entre deux cases, il garde sa direction quels que soient les murs")
	void betweenTwoBlocksItKeepsItsDirection() {
		currentBlock(Border.LEFT, Border.RIGHT);
		var start = new Position(onABlock.x() + 4, onABlock.y());
		ghost.setPosition(start);
		ghost.setDirection(POINT_LEFT);

		ghost.defaultMoving(maze);

		assertThat(ghost.getPosition()).isEqualTo(new Position(start.x() - ghost.getSpeed(), start.y()));
	}

	@Test
	@DisplayName("effrayé mais à cinq cases de Ladybug, il se promène sans fuir")
	void aFarScaredGhostWandersAround() {
		currentBlock(Border.UP, Border.DOWN);
		ladybugAt(5 * BLOCK);
		ghost.setStatus(GhostStatus.SCARED);
		ghost.setDirection(POINT_LEFT);

		ghost.moveComputedGhost(ladybug, maze);

		assertThat(ghost.getMoveStyle()).isEqualTo(Ghost.MoveStyle.MOVE_DEFAULT);
		assertThat(ghost.getPosition()).isEqualTo(after(POINT_LEFT));
	}

	@Test
	@DisplayName("à la distance d'attaque tout juste, il ne vise pas encore Ladybug")
	void atTheAttackDistanceItDoesNotChaseYet() {
		currentBlock(Border.UP, Border.DOWN);
		ladybugAt(2 * BLOCK);
		ghost.setMaximumAttackDist(2 * BLOCK);
		ghost.setDirection(POINT_RIGHT);

		ghost.moveComputedGhost(ladybug, maze);

		assertThat(ghost.getTarget()).isNull();
		assertThat(ghost.getPosition()).isEqualTo(after(POINT_RIGHT));
	}

	@Test
	@DisplayName("une Ladybug qui meurt n'attire pas les fantômes proches")
	void aDyingLadybugIsNotChased() {
		currentBlock(Border.UP, Border.DOWN);
		ladybugAt(BLOCK);
		when(ladybug.isAllowedToDoActions()).thenReturn(false);
		ghost.setMaximumAttackDist(10 * BLOCK);
		ghost.setDirection(POINT_RIGHT);

		ghost.moveComputedGhost(ladybug, maze);

		assertThat(ghost.getTarget()).isNull();
	}

	@Test
	@DisplayName("un fantôme tout juste régénéré reste immobile, qu'il soit joué ou non")
	void aRegeneratedGhostWaits() {
		ghost.setStatus(GhostStatus.REGENERATED);
		ghost.setDirection(POINT_RIGHT);

		ghost.moveComputedGhost(ladybug, maze);
		ghost.moveGhostUser(ladybug, maze, POINT_LEFT);

		assertThat(ghost.getPosition()).isEqualTo(onABlock);
		assertThat(ghost.getDirection()).isEqualTo(POINT_RIGHT);
	}

	// --- joueur humain

	@ParameterizedTest
	@EnumSource(names = { "NORMAL", "SCARED", "FLASH" })
	@DisplayName("le fantôme d'un joueur suit la direction demandée")
	void aHumanGhostFollowsTheRequest(GhostStatus status) {
		currentBlock();
		ghost.setStatus(status);

		ghost.moveGhostUser(ladybug, maze, POINT_DOWN);

		assertThat(ghost.getDirection()).isEqualTo(POINT_DOWN);
		assertThat(ghost.getPosition()).isEqualTo(after(POINT_DOWN));
		assertThat(ghost.getTarget()).isNull();
	}

	@Test
	@DisplayName("le fantôme d'un joueur avance aussi bien en largeur")
	void aHumanGhostMovesSidewaysToo() {
		currentBlock();

		ghost.moveGhostUser(ladybug, maze, POINT_RIGHT);

		assertThat(ghost.getPosition()).isEqualTo(after(POINT_RIGHT));
	}

	@Test
	@DisplayName("mangé, le fantôme d'un joueur repart tout seul vers le point de régénération")
	void aDyingHumanGhostIsDrivenByTheComputer() {
		var revivor = new Position(5 * BLOCK, 5 * BLOCK);
		when(maze.getRevivorGhostPos()).thenReturn(revivor);
		ghost.setStatus(GhostStatus.DYING);
		ghost.setPosition(new Position(onABlock.x() + 4, onABlock.y()));
		ghost.setDirection(POINT_RIGHT);

		ghost.moveGhostUser(ladybug, maze, POINT_UP);

		assertThat(ghost.getTarget()).isEqualTo(new Position(5, 5));
		assertThat(ghost.getDirection()).isEqualTo(POINT_RIGHT);
	}

	@Test
	@DisplayName("loin de Ladybug mais sensible à elle, il suit sa façon de chasser")
	void aSensitiveGhostUsesItsStrategy() {
		ladybugAt(10 * BLOCK);
		when(ghost.getSensitiveBehaviour().isActive()).thenReturn(true);
		ghost.setBehaviour(GhostBehaviour.AGGRESSIVE);
		ghost.setPosition(new Position(onABlock.x() + 4, onABlock.y()));
		ghost.setDirection(POINT_RIGHT);

		ghost.moveComputedGhost(ladybug, LevelFixtures.mazeOf(LevelFixtures.level(1)));

		assertThat(ghost.getTarget()).isEqualTo(new Position(12, 3));
	}

	@Test
	@DisplayName("arrivé sur la case visée, il s'arrête")
	void onItsTargetTheGhostStops() {
		var level = LevelFixtures.level(1);
		var realMaze = LevelFixtures.mazeOf(level);
		var block = level.getInitLadybugBlockPos();
		ghost.setPosition(Utils.convertBlockPointToGraphicPoint(block));
		ghost.setDirection(POINT_LEFT);

		ghost.moveTo(block, realMaze);

		assertThat(ghost.getDirection()).isEqualTo(POINT_ZERO);
		assertThat(ghost.getMoveStyle()).isEqualTo(Ghost.MoveStyle.MOVE_TO);
		assertThat(ghost.getTarget()).isEqualTo(block);
	}

	// --- mort, vitesse et niveau

	@Test
	@DisplayName("mangé, il se cale sur sa case, passe en DYING et prend la vitesse de retour")
	void anEatenGhostIsSetToDie() {
		var speed = mock(SpeedFunction.class);
		when(speed.getRealIndexSpeedPlus(4)).thenReturn(7);
		ghost.setSpeedFunction(speed);
		ghost.setPosition(new Position(onABlock.x() + 4, onABlock.y() + 4));

		ghost.setSettingAfterBeEaten(4);

		assertThat(ghost.getPosition()).isEqualTo(onABlock);
		assertThat(ghost.getStatus()).isEqualTo(GhostStatus.DYING);
		assertThat(ghost.getSpeedIndex()).isEqualTo(7);
		assertThat(ghost.isDying()).isTrue();
	}

	@Test
	@DisplayName("au début d'un niveau, la politique de vitesse choisit la vitesse de départ")
	void theSpeedPolicyChoosesTheStartSpeed() {
		var policy = mock(GhostSpeedPolicy.class);
		var function = mock(SpeedFunction.class);
		when(policy.startIndex(function, 4)).thenReturn(5);
		ghost.setSpeedPolicy(policy);
		ghost.setSpeedFunction(function);

		ghost.setInitSpeed(4);

		assertThat(ghost.getSpeedIndex()).isEqualTo(5);
		assertThat(ghost.getStartSpeedIndex()).isEqualTo(5);
	}

	@Test
	@DisplayName("en jeu, la vitesse ne change que sur une case exacte")
	void theSpeedOnlyChangesOnABlock() {
		var policy = mock(GhostSpeedPolicy.class);
		when(policy.currentIndex(4, 0, true, true, 60)).thenReturn(6);
		ghost.setSpeedPolicy(policy);
		ghost.setStatus(GhostStatus.SCARED);
		ghost.setPosition(new Position(onABlock.x() + 4, onABlock.y()));

		ghost.setSpeed(4, 60);

		verify(policy, never()).currentIndex(anyInt(), anyInt(), anyBoolean(), anyBoolean(), anyInt());
		assertThat(ghost.getSpeedIndex()).isEqualTo(3);

		ghost.setPosition(onABlock);
		ghost.setSpeed(4, 60);

		assertThat(ghost.getSpeedIndex()).isEqualTo(6);
	}

	@Test
	@DisplayName("le niveau est transmis au comportement sensible")
	void theLevelGoesToTheSensitiveBehaviour() {
		ghost.setNumLevel(12);

		verify(ghost.getSensitiveBehaviour()).setNumLevel(12);
	}

	@ParameterizedTest
	@EnumSource(GhostStatus.class)
	@DisplayName("effrayé ou clignotant, et eux seuls")
	void onlyScaredAndFlashAreScared(GhostStatus status) {
		ghost.setStatus(status);

		assertThat(ghost.isScaredOrFlashed()).isEqualTo(status == GhostStatus.SCARED || status == GhostStatus.FLASH);
		assertThat(ghost.isDying()).isEqualTo(status == GhostStatus.DYING);
	}

	@Test
	@DisplayName("le camouflage et le nom sont conservés")
	void camouflageAndNameAreKept() {
		assertThat(ghost.isCamouflage()).isFalse();
		ghost.setCamouflage(true);
		assertThat(ghost.isCamouflage()).isTrue();
		assertThat(ghost.getName()).isEqualTo("Krok");
		assertThat(new Ghost().getName()).isEqualTo("Ghost");
	}

	@Test
	@DisplayName("un Ladybug protégé n'est pas attrapé")
	void aProtectedLadybugIsNotCaught() {
		currentBlock();
		ladybugAt(0);
		when(ladybug.isProtected()).thenReturn(true);

		ghost.setGhostActions(List.of(ladybug), maze);

		assertThat(ghost.getGhostActions().isEatLadybug()).isFalse();
		org.mockito.Mockito.verify(ladybug, org.mockito.Mockito.never()).beCaught();
	}

	@Test
	@DisplayName("le Ladybug attrapé le sait")
	void theCaughtLadybugIsToldSo() {
		currentBlock();
		ladybugAt(0);

		ghost.setGhostActions(List.of(ladybug), maze);

		org.mockito.Mockito.verify(ladybug).beCaught();
	}
}
