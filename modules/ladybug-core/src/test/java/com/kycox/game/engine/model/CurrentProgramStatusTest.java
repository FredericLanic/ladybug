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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.maze.repo.LevelRepository;

/**
 * Le statut du programme et de la partie : chaque changement de statut est suivi de la question
 * correspondante, et le numéro de niveau passe par la sauvegarde.
 */
class CurrentProgramStatusTest {

	/** Un changement de statut, le statut attendu, et la question qui doit alors répondre « oui ». */
	private record Change(String name, java.util.function.Consumer<CurrentProgramStatus> set, GameStatus expected,
	        java.util.function.Predicate<CurrentProgramStatus> is) {
		@Override
		public String toString() {
			return name;
		}
	}

	static Stream<Change> changes() {
		return Stream.of(
		        new Change("setGameEnd", CurrentProgramStatus::setGameEnd, GameStatus.GAME_END,
		                CurrentProgramStatus::isGameEnd),
		        new Change("setGameEnding", CurrentProgramStatus::setGameEnding, GameStatus.GAME_ENDING,
		                CurrentProgramStatus::isGameEnding),
		        new Change("setGameWon", CurrentProgramStatus::setGameWon, GameStatus.GAME_WON,
		                s -> s.getGameStatus() == GameStatus.GAME_WON),
		        new Change("setGameWinning", CurrentProgramStatus::setGameWinning, GameStatus.GAME_WINNING,
		                s -> s.getGameStatus() == GameStatus.GAME_WINNING),
		        new Change("setGameStart", CurrentProgramStatus::setGameStart, GameStatus.GAME_START,
		                CurrentProgramStatus::isGameStart),
		        new Change("setGameStarting", CurrentProgramStatus::setGameStarting, GameStatus.GAME_STARTING,
		                CurrentProgramStatus::isGameStarting),
		        new Change("setInGame", CurrentProgramStatus::setInGame, GameStatus.IN_GAME,
		                CurrentProgramStatus::isInGame),
		        new Change("setGameAskForceEndGame", CurrentProgramStatus::setGameAskForceEndGame,
		                GameStatus.ASK_FORCE_END_GAME, CurrentProgramStatus::isGameAskForceEndGame),
		        new Change("setLevelEnd", CurrentProgramStatus::setLevelEnd, GameStatus.LEVEL_END,
		                CurrentProgramStatus::isLevelEnd),
		        new Change("setLevelEnding", CurrentProgramStatus::setLevelEnding, GameStatus.LEVEL_ENDING,
		                CurrentProgramStatus::isLevelEnding),
		        new Change("setLevelStart", CurrentProgramStatus::setLevelStart, GameStatus.LEVEL_START,
		                CurrentProgramStatus::isLevelStart),
		        new Change("setLevelStarting", CurrentProgramStatus::setLevelStarting, GameStatus.LEVEL_STARTING,
		                CurrentProgramStatus::isLevelStarting),
		        new Change("setProgramPresentation", CurrentProgramStatus::setProgramPresentation,
		                GameStatus.PROGRAM_PRESENTATION, CurrentProgramStatus::isProgramPresentation),
		        new Change("setProgramStart", CurrentProgramStatus::setProgramStart, GameStatus.PROGRAM_START,
		                CurrentProgramStatus::isProgramStart),
		        new Change("setProgramStarting", CurrentProgramStatus::setProgramStarting,
		                GameStatus.PROGRAM_STARTING, CurrentProgramStatus::isProgramStarting),
		        new Change("setProgramLobby", CurrentProgramStatus::setProgramLobby, GameStatus.PROGRAM_LOBBY,
		                CurrentProgramStatus::isProgramLobby),
		        new Change("setProgramAskKeepPreviousGameLevel", CurrentProgramStatus::setProgramAskKeepPreviousGameLevel,
		                GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL,
		                CurrentProgramStatus::isProgramAskKeepPreviousGameLevel));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("changes")
	@DisplayName("chaque changement de statut est reconnu par sa question, et par elle seule")
	void aStatusChangeIsRecognisedByItsQuestion(Change change) {
		var status = new CurrentProgramStatus(mock(LevelRepository.class));

		change.set().accept(status);

		assertThat(status.getGameStatus()).isEqualTo(change.expected());
		assertThat(change.is().test(status)).isTrue();
		assertThat(status).hasToString(change.expected().toString());
		// une autre question répond « non » : on change de statut, puis on repose la question
		var other = changes().filter(c -> c.expected() != change.expected()).findFirst().orElseThrow();
		assertThat(other.is().test(status)).isFalse();
	}

	@Test
	@DisplayName("le début d'un niveau retire la pause")
	void startingALevelClearsThePause() {
		var status = new CurrentProgramStatus(mock(LevelRepository.class));
		status.setGameInPause(true);

		status.setLevelStart();

		assertThat(status.isGameInPause()).isFalse();
	}

	@Test
	@DisplayName("initNumLevel remet le niveau à 0 et le sauvegarde")
	void initNumLevelResetsAndStores() {
		var repository = mock(LevelRepository.class);
		var status = new CurrentProgramStatus(repository);
		status.setNumLevel(5);

		status.initNumLevel();

		assertThat(status.getNumLevel()).isZero();
		verify(repository).saveNumLevel(0);
	}

	@Test
	@DisplayName("getStoredNumLevel relit le niveau sauvegardé")
	void getStoredNumLevelReadsTheSavedLevel() {
		var repository = mock(LevelRepository.class);
		when(repository.getNumLevel()).thenReturn(4);
		var status = new CurrentProgramStatus(repository);

		status.getStoredNumLevel();

		assertThat(status.getNumLevel()).isEqualTo(4);
	}

	@Test
	@DisplayName("niveau suivant : le numéro monte de 1, et storeNumLevel le sauvegarde")
	void nextLevelThenStore() {
		var repository = mock(LevelRepository.class);
		var status = new CurrentProgramStatus(repository);
		status.setNumLevel(2);

		status.updateNextLevel();
		status.storeNumLevel();

		assertThat(status.getNumLevel()).isEqualTo(3);
		verify(repository).saveNumLevel(3);
	}

	@ParameterizedTest(name = "{0} : après le niveau {1}, niveau {2}")
	@CsvSource({ "9, 0, 9", "9, 9, 10", "abc, 0, 1", "-3, 2, 3" })
	@DisplayName("ladybug.startLevel impose le niveau de départ, sans jamais faire reculer")
	void startLevelCanBeForced(String forced, int previous, int expected) {
		var status = new CurrentProgramStatus(mock(LevelRepository.class));
		status.setNumLevel(previous);
		System.setProperty(CurrentProgramStatus.START_LEVEL_PROPERTY, forced);
		try {
			status.updateNextLevel();
		} finally {
			System.clearProperty(CurrentProgramStatus.START_LEVEL_PROPERTY);
		}

		assertThat(status.getNumLevel()).isEqualTo(expected);
	}

	@Test
	void theNextLevelNeverFallsBelowTheChosenStartLevel() {
		var status = new CurrentProgramStatus(mock(LevelRepository.class));
		status.chooseStartLevel(4);

		status.updateNextLevel();
		assertThat(status.getNumLevel()).isEqualTo(4);
		status.updateNextLevel();
		assertThat(status.getNumLevel()).isEqualTo(5);
	}
}
