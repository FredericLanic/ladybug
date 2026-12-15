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
package com.kycox.game.engine.model.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/** La règle de mort à un seul Ladybug, et la règle d'équipe à plusieurs. */
class DeathRuleTest {
	private static final Position START = new Position(64, 96);

	private final CurrentProgramStatus status = mock(CurrentProgramStatus.class);
	private final Score score = mock(Score.class);
	private final Maze maze = mock(Maze.class);
	private final LadybugDying dying = new LadybugDying();
	private final Ladybug first = mock(Ladybug.class);
	private final Ladybug second = mock(Ladybug.class);

	@BeforeEach
	void setUp() {
		dying.setAgonyDuration(1200);
		when(status.getNumLevel()).thenReturn(3);
		when(maze.getInitLadybugPos()).thenReturn(START);
	}

	private DeathRule ruleFor(Ladybug... ladybugs) {
		return DeathRule.of(new GameModelDependencies(status, mock(GameMessaging.class), score,
		        mock(GhostsGroup.class), mock(GroupMessages.class), first, new LadybugsGroup(List.of(ladybugs)), dying,
		        mock(NewSounds.class), maze, mock(LevelState.class), mock(Doors.class), mock(SuperPowerTimer.class),
		        mock(TickScheduler.class)));
	}

	@Test
	@DisplayName("la règle suivie change avec le nombre de Ladybug réglé après sa création")
	void theFollowingRuleChoosesAtTheStartOfTheGame() {
		var group = new LadybugsGroup(List.of(first, second));
		group.setActiveCount(1);
		var rule = DeathRule.following(new GameModelDependencies(status, mock(GameMessaging.class), score,
		        mock(GhostsGroup.class), mock(GroupMessages.class), first, group, dying, mock(NewSounds.class), maze,
		        mock(LevelState.class), mock(Doors.class), mock(SuperPowerTimer.class), mock(TickScheduler.class)));

		rule.ladybugsCaught();
		verify(first).setStatus(LadybugStatus.DYING);
		when(first.getStatus()).thenReturn(LadybugStatus.DYING);
		assertThat(rule.isAgonyScene()).isTrue();
		assertThat(rule.isDeathScene()).isFalse();

		group.setActiveCount(2);
		when(second.isCaught()).thenReturn(true);
		rule.beat();
		rule.ladybugsCaught();
		rule.moveLadybugs();
		rule.settleDeaths();

		verify(second).startAgony(1200);
		assertThat(rule.isAgonyScene()).isFalse();
		assertThat(rule.isDeathScene()).isFalse();
		assertThat(rule.isDyingSoundStarting()).isTrue();
	}

	@Test
	@DisplayName("un seul Ladybug : règle classique, la partie se fige")
	void oneLadybugUsesTheClassicRule() {
		var rule = ruleFor(first);
		assertThat(rule).isInstanceOf(ClassicDeathRule.class);

		rule.beat();
		rule.settleDeaths();
		rule.ladybugsCaught();
		verify(first).setStatus(LadybugStatus.DYING);

		when(first.getStatus()).thenReturn(LadybugStatus.DYING);
		assertThat(rule.isAgonyScene()).isTrue();
		assertThat(rule.isDeathScene()).isFalse();
		assertThat(rule.isDyingSoundStarting()).isTrue();

		when(first.getStatus()).thenReturn(LadybugStatus.DEAD);
		assertThat(rule.isDeathScene()).isTrue();
		assertThat(rule.isDyingSoundStarting()).isFalse();

		rule.moveLadybugs();
		verify(first).move(maze);
	}

	@Test
	@DisplayName("à plusieurs, seul l'attrapé agonise et la partie ne se fige pas")
	void onlyTheCaughtLadybugStartsItsAgony() {
		var rule = ruleFor(first, second);
		assertThat(rule).isInstanceOf(TeamDeathRule.class);
		assertThat(rule.isDyingSoundStarting()).isFalse();
		when(second.isCaught()).thenReturn(true);

		rule.ladybugsCaught();

		verify(second).startAgony(1200);
		verify(first, never()).startAgony(1200);
		assertThat(rule.isDyingSoundStarting()).isTrue();
		assertThat(rule.isAgonyScene()).isFalse();
		assertThat(rule.isDeathScene()).isFalse();
	}

	@Test
	@DisplayName("à plusieurs, un mourant ne bouge pas")
	void aDyingLadybugDoesNotMove() {
		when(second.isAllowedToDoActions()).thenReturn(true);

		ruleFor(first, second).moveLadybugs();

		verify(second).move(maze);
		verify(first, never()).move(maze);
	}

	@Test
	@DisplayName("tant qu'un Ladybug a une vie, chaque vie bat et la partie continue")
	void theGameGoesOnWhileALadybugIsInPlay() {
		when(first.isEliminated()).thenReturn(true);

		ruleFor(first, second).beat();

		verify(first).lifeBeat(3, START);
		verify(second).lifeBeat(3, START);
		verify(status, never()).setGameEnd();
	}

	@Test
	@DisplayName("plus aucun Ladybug : la partie finit et le score est gardé")
	void theGameEndsWithoutAnyLadybug() {
		when(first.isEliminated()).thenReturn(true);
		when(second.isEliminated()).thenReturn(true);
		when(score.getScore()).thenReturn(420);

		ruleFor(first, second).beat();

		verify(score).setOldScore(420);
		verify(status).setGameEnd();
	}

	@Test
	@DisplayName("au changement de niveau, les agonies en cours sont réglées")
	void pendingDeathsAreSettledBeforeANewLevel() {
		ruleFor(first, second).settleDeaths();

		verify(first).endAgony();
		verify(second).endAgony();
	}
}
