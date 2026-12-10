package com.kycox.game.engine.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.input.PlayerInput;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.tools.Position;

/** Les ordres des joueurs connectés (étapes W2b et W3). */
class NetworkControllerTest {
	private final GameLoop gameLoop = mock(GameLoop.class);
	private final ConnectedPlayers players = mock(ConnectedPlayers.class);
	private final GameModel gameModel = mock(GameModel.class);
	private final PlayerInput input = new PlayerInput(() -> "Ladybug");
	private final NetworkController controller = new NetworkController(gameLoop, players, gameModel);

	@BeforeEach
	void runSubmittedCommandsAtOnce() {
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(gameLoop).submit(any());
		when(players.inputOf("anna")).thenReturn(Optional.of(input));
		when(players.inputOf("watcher")).thenReturn(Optional.empty());
		when(gameModel.isInGame()).thenReturn(true);
	}

	@ParameterizedTest
	@CsvSource({ "UP, 0, -1", "DOWN, 0, 1", "LEFT, -1, 0", "RIGHT, 1, 0" })
	void eachDirectionReachesTheCharacter(MoveDirection direction, int x, int y) {
		controller.move("anna", direction);

		assertThat(input.requested()).isEqualTo(new Position(x, y));
	}

	@Test
	void nothingHappensOutsideAGame() {
		when(gameModel.isInGame()).thenReturn(false);

		controller.move("anna", MoveDirection.UP);

		assertThat(input.hasRequest()).isFalse();
	}

	@Test
	void aSpectatorMovesNothing() {
		controller.move("watcher", MoveDirection.UP);

		assertThat(input.hasRequest()).isFalse();
	}

	@Test
	void aTakenCharacterIsRefused() {
		var refused = mock(Runnable.class);
		when(players.choose("anna", "Ladybug")).thenReturn(true);

		controller.choose("anna", "Ladybug", refused);
		verifyNoInteractions(refused);

		controller.choose("bob", "Ladybug", refused);
		verify(refused).run();
	}

	@Test
	void aPlayerStartsTheGameFromThePresentation() {
		var refused = mock(Runnable.class);
		when(gameModel.isProgramPresentation()).thenReturn(true);
		when(players.characterOf("anna")).thenReturn(Optional.of("Ladybug"));
		when(players.humanGhosts()).thenReturn(List.of("Blinky"));

		controller.start("anna", refused);

		verify(gameModel).startWithHumanGhosts(List.of("Blinky"));
		verifyNoInteractions(refused);
	}

	@Test
	void aSpectatorOrARunningGameCannotStart() {
		var refused = mock(Runnable.class);
		when(players.characterOf("watcher")).thenReturn(Optional.empty());
		when(gameModel.isProgramPresentation()).thenReturn(true);
		controller.start("watcher", refused);
		when(gameModel.isProgramPresentation()).thenReturn(false);
		controller.start("anna", refused);

		verify(refused, times(2)).run();
		verify(gameModel, never()).startWithHumanGhosts(any());
	}

	@Test
	void leavingFreesTheCharacter() {
		controller.leave("anna");

		verify(players).leave("anna");
	}
}
