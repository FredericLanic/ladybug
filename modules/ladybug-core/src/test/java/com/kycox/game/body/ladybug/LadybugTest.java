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
package com.kycox.game.body.ladybug;

import static com.kycox.game.tools.GameMainConstants.POINT_DOWN;
import static com.kycox.game.tools.GameMainConstants.POINT_LEFT;
import static com.kycox.game.tools.GameMainConstants.POINT_RIGHT;
import static com.kycox.game.tools.GameMainConstants.POINT_UP;
import static com.kycox.game.tools.GameMainConstants.POINT_ZERO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.EnumSet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.maze.Border;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.maths.SpeedFunction;

/** Ladybug : ce qu'elle fait sur sa case, comment elle avance et comment elle repart d'un niveau. */
class LadybugTest {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** Les indicateurs d'une case, tels que {@link ScreenBlock} les range. */
	private static final int POINT = 16;
	private static final int MEGA_POINT = 32;

	private final Ladybug ladybug = new Ladybug();
	private final Maze maze = mock(Maze.class);
	private final Position onABlock = new Position(2 * BLOCK, 3 * BLOCK);

	@BeforeEach
	void setUp() {
		ladybug.setPosition(onABlock);
		ladybug.setSpeedIndex(3);
	}

	private ScreenBlock currentBlock(int content, Border... borders) {
		var set = EnumSet.noneOf(Border.class);
		for (var border : borders) {
			set.add(border);
		}
		var block = new ScreenBlock(content, set);
		when(maze.getScreenBlock(any())).thenReturn(block);
		return block;
	}

	@Test
	@DisplayName("au départ, Ladybug n'a rien mangé et regarde vers le haut")
	void aNewLadybugHasEatenNothing() {
		assertThat(ladybug.isEatenAPoint()).isFalse();
		assertThat(ladybug.isEatenAMegaPoint()).isFalse();
		assertThat(ladybug.isToBeTeleported()).isFalse();
		assertThat(ladybug.hasEatenAFruit()).isFalse();
		assertThat(ladybug.getEatenAIdRefFruit()).isEqualTo(GameMainConstants.NOFRUITID);
		assertThat(ladybug.getViewDirection()).isEqualTo(POINT_UP);
	}

	@Test
	@DisplayName("sur une case, elle note la gomme et le fruit qu'elle y trouve")
	void sheSeesThePointAndTheFruitOfHerBlock() {
		var block = currentBlock(POINT);
		block.setIdRefFruit(4);

		var actions = ladybug.setActions(maze);

		assertThat(actions.getCurrentScreenBlock()).isSameAs(block);
		assertThat(ladybug.isEatenAPoint()).isTrue();
		assertThat(ladybug.isEatenAMegaPoint()).isFalse();
		assertThat(ladybug.isToBeTeleported()).isFalse();
		assertThat(ladybug.hasEatenAFruit()).isTrue();
		assertThat(ladybug.getEatenAIdRefFruit()).isEqualTo(4);
	}

	@Test
	@DisplayName("sur une case, elle note la méga-gomme et le téléporteur")
	void sheSeesTheMegaPointAndTheTeleport() {
		currentBlock(MEGA_POINT).addTeleportation(new Position(5, 5));

		ladybug.setActions(maze);

		assertThat(ladybug.isEatenAMegaPoint()).isTrue();
		assertThat(ladybug.isToBeTeleported()).isTrue();
		assertThat(ladybug.isEatenAPoint()).isFalse();
	}

	@Test
	@DisplayName("entre deux cases, elle ne mange rien")
	void nothingIsEatenBetweenTwoBlocks() {
		currentBlock(POINT);
		ladybug.setPosition(new Position(onABlock.x() + 4, onABlock.y()));

		var actions = ladybug.setActions(maze);

		assertThat(actions.getCurrentScreenBlock()).isNull();
		assertThat(ladybug.isEatenAPoint()).isFalse();
	}

	@ParameterizedTest
	@EnumSource(value = LadybugStatus.class, names = { "DYING", "DEAD" })
	@DisplayName("prise au battement d'une méga-gomme et d'un téléporteur, elle ne les signale plus ensuite")
	void aCaughtLadybugDropsTheFlagsOfHerLastBeat(LadybugStatus status) {
		currentBlock(MEGA_POINT).addTeleportation(new Position(5, 5));
		ladybug.setActions(maze);
		ladybug.setStatus(status);

		ladybug.setActions(maze);

		assertThat(ladybug.isEatenAMegaPoint()).isFalse();
		assertThat(ladybug.isToBeTeleported()).isFalse();
	}

	@Test
	@DisplayName("morte, elle ne mange plus rien")
	void aDeadLadybugEatsNothing() {
		currentBlock(POINT);
		ladybug.setStatus(LadybugStatus.DEAD);

		var actions = ladybug.setActions(maze);

		assertThat(actions.getCurrentScreenBlock()).isNull();
		assertThat(ladybug.isEatenAPoint()).isFalse();
	}

	@ParameterizedTest(name = "elle va vers ({0},{1}), demande ({2},{3})")
	@CsvSource({ "1, 0, -1, 0", "-1, 0, 1, 0", "0, 1, 0, -1", "0, -1, 0, 1" })
	@DisplayName("le demi-tour est accepté même au milieu d'une case, dans les quatre sens")
	void aUTurnIsAcceptedBetweenTwoBlocks(int dx, int dy, int rx, int ry) {
		ladybug.setPosition(new Position(onABlock.x() + 4, onABlock.y()));
		ladybug.setDirection(new Position(dx, dy));
		ladybug.getPlayerInput().request(new Position(rx, ry));

		ladybug.setActions(maze);

		assertThat(ladybug.getDirection()).isEqualTo(new Position(rx, ry));
		assertThat(ladybug.getViewDirection()).isEqualTo(new Position(rx, ry));
	}

	@Test
	@DisplayName("au milieu d'une case, un virage attend le carrefour")
	void aTurnWaitsForTheNextBlock() {
		ladybug.setPosition(new Position(onABlock.x() + 4, onABlock.y()));
		ladybug.setDirection(POINT_RIGHT);
		ladybug.getPlayerInput().request(POINT_DOWN);

		ladybug.setActions(maze);

		assertThat(ladybug.getDirection()).isEqualTo(POINT_RIGHT);
		assertThat(ladybug.getViewDirection()).isEqualTo(POINT_UP);
	}

	@Test
	@DisplayName("sur une case, un virage libre change la direction, le regard et la position")
	void aFreeTurnIsTaken() {
		currentBlock(0);
		ladybug.setDirection(POINT_RIGHT);
		ladybug.getPlayerInput().request(POINT_DOWN);

		ladybug.move(maze);

		assertThat(ladybug.getDirection()).isEqualTo(POINT_DOWN);
		assertThat(ladybug.getViewDirection()).isEqualTo(POINT_DOWN);
		assertThat(ladybug.getPosition()).isEqualTo(new Position(onABlock.x(), onABlock.y() + ladybug.getSpeed()));
	}

	@Test
	@DisplayName("un virage contre un mur est ignoré : elle continue et regarde au même endroit")
	void aTurnIntoAWallIsIgnored() {
		currentBlock(0, Border.DOWN);
		ladybug.setDirection(POINT_RIGHT);
		ladybug.getPlayerInput().request(POINT_DOWN);

		ladybug.move(maze);

		assertThat(ladybug.getDirection()).isEqualTo(POINT_RIGHT);
		assertThat(ladybug.getViewDirection()).isEqualTo(POINT_UP);
		assertThat(ladybug.getPosition()).isEqualTo(new Position(onABlock.x() + ladybug.getSpeed(), onABlock.y()));
	}

	@Test
	@DisplayName("entre deux cases, elle avance sans regarder les murs")
	void betweenTwoBlocksSheKeepsGoing() {
		currentBlock(0, Border.LEFT, Border.RIGHT);
		var start = new Position(onABlock.x() - 4, onABlock.y());
		ladybug.setPosition(start);
		ladybug.setDirection(POINT_LEFT);

		ladybug.move(maze);

		assertThat(ladybug.getPosition()).isEqualTo(new Position(start.x() - ladybug.getSpeed(), start.y()));
		assertThat(ladybug.getDirection()).isEqualTo(POINT_LEFT);
	}

	@Test
	@DisplayName("sur un téléporteur, elle arrive de l'autre côté au lieu d'avancer")
	void sheTeleportsInsteadOfWalking() {
		var departure = currentBlock(0);
		departure.addTeleportation(new Position(10, 3));
		ladybug.setDirection(POINT_RIGHT);
		ladybug.setActions(maze);

		ladybug.move(maze);

		assertThat(ladybug.getPosition()).isEqualTo(new Position(10 * BLOCK + ladybug.getSpeed(), 3 * BLOCK));
	}

	@ParameterizedTest
	@EnumSource(LadybugStatus.class)
	@DisplayName("elle ne peut plus agir quand elle meurt ou qu'elle est morte")
	void aDyingOrDeadLadybugCannotAct(LadybugStatus status) {
		ladybug.setStatus(status);

		assertThat(ladybug.isAllowedToDoActions())
		        .isEqualTo(status != LadybugStatus.DYING && status != LadybugStatus.DEAD);
	}

	@Test
	@DisplayName("un nouveau niveau la remet à sa place, immobile, vivante et à la vitesse du niveau")
	void aNewLevelPutsHerBackAtTheStart() {
		var speed = mock(SpeedFunction.class);
		when(speed.getRealIndexSpeed(6)).thenReturn(5);
		ladybug.setSpeedFunction(speed);
		ladybug.setDirection(POINT_LEFT);
		ladybug.setStatus(LadybugStatus.DYING);
		ladybug.getPlayerInput().request(POINT_DOWN);

		ladybug.settingsForNewLevel(6, new Position(48, 96));

		assertThat(ladybug.getPosition()).isEqualTo(new Position(48, 96));
		assertThat(ladybug.getDirection()).isEqualTo(POINT_ZERO);
		assertThat(ladybug.getViewDirection()).isEqualTo(POINT_ZERO);
		assertThat(ladybug.getPlayerInput().hasRequest()).isFalse();
		assertThat(ladybug.getStatus()).isEqualTo(LadybugStatus.NORMAL);
		assertThat(ladybug.getSpeedIndex()).isEqualTo(5);
		assertThat(ladybug.getStartSpeedIndex()).isEqualTo(5);
	}

	@Test
	@DisplayName("son texte donne sa position")
	void itsTextGivesItsPosition() {
		assertThat(ladybug).hasToString("Ladybug position: " + onABlock);
		assertThat(ladybug.getName()).isEqualTo("Ladybug");
	}

	/** Une fonction de vitesse factice : le retour en jeu relit la vitesse du niveau. */
	private void givenASpeed() {
		var speed = mock(com.kycox.game.tools.maths.SpeedFunction.class);
		when(speed.getRealIndexSpeed(4)).thenReturn(2);
		ladybug.setSpeedFunction(speed);
	}

	/** Fait battre la vie de Ladybug ce nombre de fois. */
	private void lifeBeats(int beats, Position start) {
		for (var i = 0; i < beats; i++) {
			ladybug.lifeBeat(4, start, true);
		}
	}

	@Test
	@DisplayName("mourante, elle ne mange plus rien")
	void aDyingLadybugEatsNothing() {
		ladybug.setPosition(onABlock);
		currentBlock(POINT);
		ladybug.startAgony(120);

		var actions = ladybug.setActions(maze);

		assertThat(actions.isEatenAPoint()).isFalse();
	}

	@Test
	@DisplayName("à la fin de son agonie, elle perd une vie et revient au départ, protégée 3 s")
	void afterTheAgonyItComesBackProtected() {
		givenASpeed();
		ladybug.setLeftLifes(3);
		ladybug.setPosition(new Position(0, 0));
		ladybug.startAgony(120);

		lifeBeats(2, onABlock);
		assertThat(ladybug.getStatus()).isEqualTo(LadybugStatus.DYING);
		lifeBeats(1, onABlock);

		assertThat(ladybug.getStatus()).isEqualTo(LadybugStatus.NORMAL);
		assertThat(ladybug.getLeftLifes()).isEqualTo(2);
		assertThat(ladybug.getPosition()).isEqualTo(onABlock);
		assertThat(ladybug.getSpeedIndex()).isEqualTo(2);
		assertThat(ladybug.isProtected()).isTrue();
		assertThat(ladybug.isEliminated()).isFalse();

		var protection = GameMainConstants.LADYBUG_PROTECTION_MS / GameMainConstants.PACE;
		lifeBeats(protection - 1, onABlock);
		assertThat(ladybug.isProtected()).isTrue();
		lifeBeats(2, onABlock);
		assertThat(ladybug.isProtected()).isFalse();
	}

	@Test
	@DisplayName("sans vie à la fin de l'agonie, elle reste hors jeu")
	void withoutALifeItStaysOut() {
		ladybug.setLeftLifes(1);
		ladybug.startAgony(40);

		lifeBeats(1, onABlock);

		assertThat(ladybug.getStatus()).isEqualTo(LadybugStatus.DEAD);
		assertThat(ladybug.isEliminated()).isTrue();
		assertThat(ladybug.isProtected()).isFalse();
	}

	@Test
	@DisplayName("morte avec des vies (avant une partie), elle n'est pas éliminée")
	void deadWithLivesIsNotEliminated() {
		ladybug.setLeftLifes(3);
		ladybug.setStatus(LadybugStatus.DEAD);

		assertThat(ladybug.isEliminated()).isFalse();
	}

	@Test
	@DisplayName("attrapée, elle le note jusqu'au battement suivant")
	void beingCaughtLastsOneBeat() {
		ladybug.setPosition(onABlock);
		currentBlock(POINT);
		ladybug.beCaught();
		assertThat(ladybug.isCaught()).isTrue();

		ladybug.setActions(maze);

		assertThat(ladybug.isCaught()).isFalse();
	}

	@Test
	@DisplayName("une agonie écourtée coûte bien une vie, et rien hors agonie")
	void endingTheAgonyCostsALife() {
		ladybug.setLeftLifes(2);
		ladybug.endAgony(true);
		assertThat(ladybug.getLeftLifes()).isEqualTo(2);

		ladybug.startAgony(1000);
		ladybug.endAgony(true);
		assertThat(ladybug.getLeftLifes()).isEqualTo(1);
		assertThat(ladybug.isEliminated()).isFalse();

		ladybug.startAgony(1000);
		ladybug.endAgony(true);
		assertThat(ladybug.isEliminated()).isTrue();
	}

	@Test
	@DisplayName("sans compter les vies, l'agonie n'en coûte aucune : le Ladybug de l'ordinateur reste en jeu")
	void anAgonyThatDoesNotCountCostsNothing() {
		ladybug.setLeftLifes(1);
		ladybug.startAgony(1000);
		ladybug.endAgony(false);

		assertThat(ladybug.getLeftLifes()).isEqualTo(1);
		assertThat(ladybug.isEliminated()).isFalse();
	}

	@Test
	@DisplayName("le nom est « Ladybug » par défaut, et se règle pour en distinguer plusieurs")
	void theNameTellsLadybugsApart() {
		assertThat(ladybug.getName()).isEqualTo("Ladybug");

		ladybug.setName("Paprika");

		assertThat(ladybug.getName()).isEqualTo("Paprika");
	}
}
