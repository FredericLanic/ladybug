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
package com.kycox.game.engine.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.SnapshotPublisher;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.snapshot.GameSnapshot;

import org.mockito.ArgumentCaptor;

/** Les parties du serveur annoncent leurs photos comme le jeu local, par le diffuseur du poste. */
class RemoteGamesTest {
	private final SnapshotPublisher publisher = mock(SnapshotPublisher.class);
	private final GameModelForController model = mock(GameModelForController.class);
	private final OnlineSession session = mock(OnlineSession.class);
	private final RemoteGames games = new RemoteGames(publisher, model, mock(GameMessaging.class));

	@Test
	void aPhotoOfTheOpenedGameIsPublishedWithTheLocalModel() {
		when(session.character()).thenReturn(Optional.of("Krok"));
		var game = games.open(session);
		var layout = new ServerMessage.Layout(2, 0, 0, null, List.of(), List.of());
		var frame = new ServerMessage.Frame(2, GameStatus.IN_GAME, 1, 7, 1, List.of(), List.of(), List.of(),
		        List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());

		game.receive(List.of(layout, frame, frame, frame));

		var photo = ArgumentCaptor.forClass(GameSnapshot.class);
		verify(publisher).publish(eq(model), photo.capture());
		assertThat(photo.getValue().score()).isEqualTo(7);
	}
}
