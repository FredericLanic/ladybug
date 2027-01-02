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
package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.server.controller.NetworkController;
import com.kycox.game.server.controller.WaitingRoom;

/** Les messages reçus d'un navigateur et les cas de refus (étape W3). */
class GameWebSocketHandlerTest {
	private final NetworkController controller = mock(NetworkController.class);
	private final WaitingRoom room = mock(WaitingRoom.class);
	private final GameLoop gameLoop = mock(GameLoop.class);
	private final MessageCodec codec = new MessageCodec();
	private final ClientSessions sessions = new ClientSessions(codec, player -> null);
	private final WebSocketSession session = mock(WebSocketSession.class);
	private final GameSession game = mock(GameSession.class);
	private final GameRegistry games = mock(GameRegistry.class);
	private final GameWebSocketHandler handler = new GameWebSocketHandler(games, codec, Runnable::run);

	@BeforeEach
	void connect() {
		when(game.controller()).thenReturn(controller);
		when(game.room()).thenReturn(room);
		when(game.gameLoop()).thenReturn(gameLoop);
		when(game.clients()).thenReturn(sessions);
		when(games.shared()).thenReturn(game);
		when(session.getId()).thenReturn("s1");
		when(session.isOpen()).thenReturn(true);
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(gameLoop).submit(any());
		handler.afterConnectionEstablished(session);
	}

	private void receive(String json) throws Exception {
		handler.handleMessage(session, new TextMessage(json));
	}

	private void receive(ClientMessage message) throws Exception {
		receive(codec.encode(message));
	}

	private void hello() throws Exception {
		receive(new ClientMessage.Hello(Protocol.VERSION));
	}

	private List<ServerMessage> sent() throws IOException {
		var texts = ArgumentCaptor.forClass(TextMessage.class);
		verify(session, atLeast(0)).sendMessage(texts.capture());
		return texts.getAllValues().stream().map(text -> codec.decodeFromServer(text.getPayload())).toList();
	}

	private void assertDismissed(RejectionReason reason) throws IOException {
		assertThat(sent()).last().isEqualTo(new ServerMessage.Rejected(reason));
		verify(session).close(CloseStatus.POLICY_VIOLATION);
	}

	@Test
	void aBrowserThatSendsTooManyMessagesIsDisconnected() throws Exception {
		var limited = new GameWebSocketHandler(games, codec, Runnable::run, new ConnectionLimits(30, 2, 10),
		        java.time.Clock.systemUTC());
		limited.afterConnectionEstablished(session);

		for (var message = 0; message < 100; message++) {
			limited.handleMessage(session, new TextMessage(codec.encode(new ClientMessage.Hello(Protocol.VERSION))));
		}

		verify(session).close(CloseStatus.POLICY_VIOLATION);
	}

	@Test
	void aBrowserThatGuessesSessionCodesIsDisconnected() throws Exception {
		when(games.joinFrom(any(), any())).thenReturn(Optional.empty());
		var limited = new GameWebSocketHandler(games, codec, Runnable::run, new ConnectionLimits(30, 1000, 2),
		        java.time.Clock.systemUTC());
		limited.afterConnectionEstablished(session);
		limited.handleMessage(session, new TextMessage(codec.encode(new ClientMessage.Hello(Protocol.VERSION))));

		for (var guess = 0; guess < 3; guess++) {
			limited.handleMessage(session, new TextMessage(codec.encode(new ClientMessage.JoinSession("AAA" + guess))));
		}

		verify(session).close(CloseStatus.POLICY_VIOLATION);
	}

	@Test
	void aBrowserBeyondTheConnectionLimitIsTurnedAway() throws Exception {
		var limited = new GameWebSocketHandler(games, codec, Runnable::run, new ConnectionLimits(1, 60, 10),
		        java.time.Clock.systemUTC());
		var second = mock(WebSocketSession.class);
		when(second.getId()).thenReturn("s2");
		when(second.isOpen()).thenReturn(true);
		limited.afterConnectionEstablished(session);

		limited.afterConnectionEstablished(second);

		verify(second).close(CloseStatus.SERVICE_OVERLOAD);
		verify(session, never()).close(any());
		// celui qui est refusé n'est pas enregistré : son départ ne change rien
		limited.afterConnectionClosed(second, CloseStatus.SERVICE_OVERLOAD);
	}

	@Test
	void aHelloIsWelcomedWithATemporaryName() throws Exception {
		hello();

		assertThat(sent()).containsExactly(new ServerMessage.Welcome(Protocol.VERSION, "joueur-1"));
	}

	@Test
	void aBrowserDoesNotEnterTheRoomOfTheSharedGame() throws Exception {
		when(games.isShared(game)).thenReturn(true);

		hello();

		assertThat(sent()).first().isInstanceOf(ServerMessage.Welcome.class);
		verify(room, never()).join(any());
	}

	@Test
	void aBrowserThatNeverSaidHelloHasNoPlaceToGiveBack() {
		handler.afterConnectionClosed(session, CloseStatus.NORMAL);

		verify(games, never()).quit(any());
	}

	@Test
	void aBrowserThatLeavesGivesItsPlaceBack() throws Exception {
		hello();

		handler.afterConnectionClosed(session, CloseStatus.NORMAL);

		verify(room).leave("joueur-1");
		verify(games).quit(game);
	}

	@Test
	void anUnreadableMessageClosesTheConnectionAndWhatFollowsIsIgnored() throws Exception {
		receive("pas du JSON");
		hello();

		assertDismissed(RejectionReason.UNREADABLE_MESSAGE);
		assertThat(sent()).hasSize(1);
	}

	@Test
	void anotherProtocolVersionIsRefused() throws Exception {
		receive(new ClientMessage.Hello(Protocol.VERSION + 1));

		assertDismissed(RejectionReason.OUTDATED_PAGE);
	}

	@Test
	void anOrderBeforeTheHelloIsRefused() throws Exception {
		receive(new ClientMessage.Move(MoveDirection.UP));

		assertDismissed(RejectionReason.HELLO_EXPECTED);
		verifyNoInteractions(controller);
	}

	@Test
	void aSecondHelloIsRefused() throws Exception {
		hello();
		hello();

		assertDismissed(RejectionReason.HELLO_ALREADY_RECEIVED);
	}

	@Test
	void theOrdersReachTheController() throws Exception {
		hello();

		receive(new ClientMessage.Move(MoveDirection.LEFT));
		receive(new ClientMessage.ChooseCharacter("Ladybug"));
		receive(new ClientMessage.Start());
		receive(new ClientMessage.Ready(true));
		receive(new ClientMessage.ExpectPlayers(2));

		verify(controller).move("joueur-1", MoveDirection.LEFT);
		verify(room).join("joueur-1");
		verify(room).choose(eq("joueur-1"), eq("Ladybug"), any());
		verify(room).expect(eq("joueur-1"), eq(2), any());
		verify(room).start(eq("joueur-1"), any());
		verify(room).ready(eq("joueur-1"), eq(true), any());
	}

	@Test
	void aRefusedRequestKeepsThePlayerConnected() throws Exception {
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(2).run();
			return null;
		}).when(room).choose(any(), any(), any());
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(2).run();
			return null;
		}).when(room).expect(any(), anyInt(), any());
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(1).run();
			return null;
		}).when(room).start(any(), any());
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(2).run();
			return null;
		}).when(room).ready(any(), anyBoolean(), any());
		hello();

		receive(new ClientMessage.ChooseCharacter("Ladybug"));
		receive(new ClientMessage.Start());
		receive(new ClientMessage.ExpectPlayers(9));
		receive(new ClientMessage.Ready(true));

		assertThat(sent()).contains(new ServerMessage.Rejected(RejectionReason.CHARACTER_UNAVAILABLE),
		        new ServerMessage.Rejected(RejectionReason.PLAYER_COUNT_REFUSED),
		        new ServerMessage.Rejected(RejectionReason.START_IMPOSSIBLE),
		        new ServerMessage.Rejected(RejectionReason.CONFIRMATION_REFUSED));
		verify(session, never()).close(any());
	}

	@Test
	void aPlayerWhoLeavesFreesTheCharacter() throws Exception {
		hello();

		handler.handleTransportError(session, new IOException("cut"));
		handler.afterConnectionClosed(session, CloseStatus.NORMAL);
		sessions.send(new ServerMessage.Rejected(RejectionReason.SERVER_FULL));

		verify(room).leave("joueur-1");
		assertThat(sent()).hasSize(1);
	}

	@Test
	void leavingWithoutHelloOrTwiceDoesNothing() throws Exception {
		handler.afterConnectionClosed(session, CloseStatus.NORMAL);
		handler.afterConnectionClosed(session, CloseStatus.NORMAL);
		hello();

		verifyNoInteractions(controller);
		assertThat(sent()).isEmpty();
	}

	private final GameSession target = mock(GameSession.class);
	private final WaitingRoom targetRoom = mock(WaitingRoom.class);

	private void prepareTarget() {
		when(target.room()).thenReturn(targetRoom);
		when(target.gameLoop()).thenReturn(gameLoop);
		when(target.clients()).thenReturn(new ClientSessions(codec, player -> null));
	}

	@Test
	void soloOpensAPrivateGameAndStartsIt() throws Exception {
		prepareTarget();
		when(games.openFrom(game)).thenReturn(Optional.of(target));
		hello();

		receive(new ClientMessage.PlaySolo(new GameSettings(true, 2)));

		verify(room).leave("joueur-1");
		verify(targetRoom).join("joueur-1");
		verify(targetRoom).settings(eq("joueur-1"), eq(true), eq(2), eq(true), any());
		verify(targetRoom).expect(eq("joueur-1"), eq(1), any());
		verify(targetRoom).ready(eq("joueur-1"), eq(true), any());
		verify(targetRoom).start(eq("joueur-1"), any());
	}

	@Test
	void creatingASessionSendsItsCode() throws Exception {
		prepareTarget();
		when(games.openFrom(game)).thenReturn(Optional.of(target));
		when(games.codeOf(target)).thenReturn("K7F2");
		hello();

		receive(new ClientMessage.CreateSession(3, new GameSettings(false, 1)));

		verify(targetRoom).expect(eq("joueur-1"), eq(3), any());
		assertThat(sent()).contains(new ServerMessage.SessionCreated("K7F2"));
	}

	@Test
	void joiningAndLeavingMoveTheBrowser() throws Exception {
		prepareTarget();
		when(games.joinFrom(game, "K7F2")).thenReturn(Optional.of(target));
		when(games.sharedFrom(target)).thenReturn(target);
		hello();

		receive(new ClientMessage.JoinSession("K7F2"));
		receive(new ClientMessage.Leave());

		verify(room).leave("joueur-1");
		verify(targetRoom).join("joueur-1");
		verify(targetRoom, never()).leave(any());
	}

	@Test
	void aMoveIsRefusedWithoutAPlaceOrAKnownCode() throws Exception {
		when(games.openFrom(game)).thenReturn(Optional.empty());
		when(games.joinFrom(game, "ZZZZ")).thenReturn(Optional.empty());
		hello();

		receive(new ClientMessage.PlaySolo(new GameSettings(false, 1)));
		receive(new ClientMessage.CreateSession(2, new GameSettings(false, 1)));
		receive(new ClientMessage.JoinSession("ZZZZ"));

		assertThat(sent()).contains(new ServerMessage.Rejected(RejectionReason.SERVER_FULL),
		        new ServerMessage.Rejected(RejectionReason.UNKNOWN_SESSION));
		verify(room, never()).leave(any());
	}

	@Test
	void refusedSettingsAreReported() throws Exception {
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(4).run();
			return null;
		}).when(room).settings(any(), anyBoolean(), anyInt(), anyBoolean(), any());
		hello();

		receive(new ClientMessage.ChangeSettings(new GameSettings(false, 99)));

		assertThat(sent()).contains(new ServerMessage.Rejected(RejectionReason.SETTINGS_REFUSED));
	}

	@Test
	void theNumberOfLadybugsIsPassedToTheRoomWhichMayRefuseIt() throws Exception {
		doAnswer(invocation -> {
			invocation.<Runnable>getArgument(2).run();
			return null;
		}).when(room).setLadybugCount(any(), anyInt(), any());
		hello();

		receive(new ClientMessage.SetLadybugCount(9));

		verify(room).setLadybugCount(eq("joueur-1"), eq(9), any());
		assertThat(sent()).contains(new ServerMessage.Rejected(RejectionReason.LADYBUG_COUNT_REFUSED));
	}

	@Test
	void theSettingsOfASessionAreNotThoseOfASoloGame() throws Exception {
		hello();

		receive(new ClientMessage.ChangeSettings(new GameSettings(true, 3)));

		verify(room).settings(eq("joueur-1"), eq(true), eq(3), eq(false), any());
	}
}
