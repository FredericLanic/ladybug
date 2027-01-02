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
package com.kycox.game.server.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
}
