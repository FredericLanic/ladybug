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
package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.maze.repo.LevelRepository;

/** Chaque changement de statut répond « oui » à sa question, et à elle seule. */
class CurrentProgramStatusQuestionsTest {

	private record Step(GameStatus status, Consumer<CurrentProgramStatus> change,
	        Predicate<CurrentProgramStatus> question) {
	}

	private static final List<Step> STEPS = List.of(
	        new Step(GameStatus.GAME_END, CurrentProgramStatus::setGameEnd, CurrentProgramStatus::isGameEnd),
	        new Step(GameStatus.GAME_ENDING, CurrentProgramStatus::setGameEnding, CurrentProgramStatus::isGameEnding),
	        new Step(GameStatus.GAME_START, CurrentProgramStatus::setGameStart, CurrentProgramStatus::isGameStart),
	        new Step(GameStatus.GAME_STARTING, CurrentProgramStatus::setGameStarting,
	                CurrentProgramStatus::isGameStarting),
	        new Step(GameStatus.IN_GAME, CurrentProgramStatus::setInGame, CurrentProgramStatus::isInGame),
	        new Step(GameStatus.ASK_FORCE_END_GAME, CurrentProgramStatus::setGameAskForceEndGame,
	                CurrentProgramStatus::isGameAskForceEndGame),
	        new Step(GameStatus.LEVEL_END, CurrentProgramStatus::setLevelEnd, CurrentProgramStatus::isLevelEnd),
	        new Step(GameStatus.LEVEL_ENDING, CurrentProgramStatus::setLevelEnding,
	                CurrentProgramStatus::isLevelEnding),
	        new Step(GameStatus.LEVEL_START, CurrentProgramStatus::setLevelStart, CurrentProgramStatus::isLevelStart),
	        new Step(GameStatus.LEVEL_STARTING, CurrentProgramStatus::setLevelStarting,
	                CurrentProgramStatus::isLevelStarting),
	        new Step(GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL,
	                CurrentProgramStatus::setProgramAskKeepPreviousGameLevel,
	                CurrentProgramStatus::isProgramAskKeepPreviousGameLevel),
	        new Step(GameStatus.PROGRAM_PRESENTATION, CurrentProgramStatus::setProgramPresentation,
	                CurrentProgramStatus::isProgramPresentation),
	        new Step(GameStatus.PROGRAM_START, CurrentProgramStatus::setProgramStart,
	                CurrentProgramStatus::isProgramStart),
	        new Step(GameStatus.PROGRAM_STARTING, CurrentProgramStatus::setProgramStarting,
	                CurrentProgramStatus::isProgramStarting),
	        new Step(GameStatus.PROGRAM_LOBBY, CurrentProgramStatus::setProgramLobby,
	                CurrentProgramStatus::isProgramLobby));

	static Stream<Arguments> statuses() {
		return STEPS.stream().map(step -> Arguments.of(step.status(), step));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("statuses")
	@DisplayName("le statut posé est le seul reconnu")
	void onlyTheCurrentStatusAnswersYes(GameStatus expected, Step current) {
		var status = new CurrentProgramStatus(mock(LevelRepository.class));

		current.change().accept(status);

		assertThat(status.getGameStatus()).isEqualTo(expected);
		assertThat(status).hasToString(expected.toString());
		STEPS.forEach(step -> assertThat(step.question().test(status)).as("question %s", step.status())
		        .isEqualTo(step.status() == expected));
	}
}
