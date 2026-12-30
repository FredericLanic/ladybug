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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kycox.game.client.OnlineSession;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.input.InputSource;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.protocol.NoticeCode;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/** La partie distante : images du serveur, photos publiées, question « quitter ? » et ordres. */
class OnlineGameTest {
	private static final long START = 1_000;

	private final OnlineSession session = mock(OnlineSession.class);
	private final GameMessaging messaging = mock(GameMessaging.class);
	private final List<GameSnapshot> published = new ArrayList<>();
	private long now = START;
	private OnlineGame game;

	@BeforeEach
	void setUp() {
		when(session.character()).thenReturn(Optional.of("Krok"));
		game = new OnlineGame(session, published::add, messaging, () -> now);
	}

	private static ServerMessage layout() {
		return new ServerMessage.Layout(2, 0, 0, null, List.of(), List.of());
	}

	private static ServerMessage frame(GameStatus status, int score) {
		return new ServerMessage.Frame(2, status, 1, score, 1, List.of(), List.of(), List.of(), List.of(), false,
		        List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
	}

	/** Trois images de jeu d'un coup : le tampon commence à les rendre, la première sort. */
	private void startPlaying() {
		game.receive(List.of(layout(), frame(GameStatus.IN_GAME, 1), frame(GameStatus.IN_GAME, 2),
		        frame(GameStatus.IN_GAME, 3)));
	}

	private List<Integer> publishedScores() {
		return published.stream().map(GameSnapshot::score).toList();
	}

	@Test
	void nothingIsShownBeforeTheFramesCome() {
		game.beat();

		assertThat(game.isPlaying()).isFalse();
		assertThat(published).isEmpty();
	}

	@Test
	void framesBeforeTheirLayoutShowNothing() {
		game.receive(List.of(frame(GameStatus.IN_GAME, 1), frame(GameStatus.IN_GAME, 2),
		        frame(GameStatus.IN_GAME, 3)));

		assertThat(game.isPlaying()).isFalse();
		assertThat(published).isEmpty();
	}

	@Test
	void theFirstGameFrameStartsTheGameAndIsPublished() {
		startPlaying();

		assertThat(game.isPlaying()).isTrue();
		assertThat(publishedScores()).containsExactly(1);
		assertThat(published.get(0).status()).isEqualTo(GameStatus.IN_GAME);
	}

	@Test
	void theBufferGivesTheFollowingFramesOnePerBeat() {
		startPlaying();

		now += 40;
		game.beat();
		now += 40;
		game.beat();

		assertThat(publishedScores()).containsExactly(1, 2, 3);
	}

	@Test
	void theRoomFramesAreNotAGame() {
		game.receive(List.of(layout(), frame(GameStatus.PROGRAM_PRESENTATION, 0),
		        frame(GameStatus.PROGRAM_PRESENTATION, 0), frame(GameStatus.PROGRAM_PRESENTATION, 0)));

		assertThat(game.isPlaying()).isFalse();
		assertThat(published).isEmpty();
	}

	@Test
	void theReturnOfThePresentationEndsTheGameAndForgetsTheQuestion() {
		startPlaying();
		game.askToQuit();

		game.receive(List.of(frame(GameStatus.PROGRAM_PRESENTATION, 0), frame(GameStatus.PROGRAM_PRESENTATION, 0),
		        frame(GameStatus.PROGRAM_PRESENTATION, 0), frame(GameStatus.PROGRAM_PRESENTATION, 0)));
		for (var beat = 0; beat < 6; beat++) {
			now += 40;
			game.beat();
		}

		assertThat(game.isPlaying()).isFalse();
		assertThat(game.isQuitAsked()).isFalse();
	}

	@Test
	void theQuestionShowsTheQuitScreenAtOnceAndOnEveryFollowingFrame() {
		startPlaying();

		game.askToQuit();
		now += 40;
		game.beat();

		assertThat(game.isQuitAsked()).isTrue();
		assertThat(published).extracting(GameSnapshot::status).containsExactly(GameStatus.IN_GAME,
		        GameStatus.ASK_FORCE_END_GAME, GameStatus.ASK_FORCE_END_GAME);
	}

	@Test
	void answeringNoGivesTheGameScreenBack() {
		startPlaying();
		game.askToQuit();

		game.continuePlaying();

		assertThat(game.isQuitAsked()).isFalse();
		assertThat(published.get(published.size() - 1).status()).isEqualTo(GameStatus.IN_GAME);
	}

	@Test
	void theQuestionIsIgnoredOutsideAGame() {
		game.askToQuit();
		game.continuePlaying();

		assertThat(game.isQuitAsked()).isFalse();
		assertThat(published).isEmpty();
	}

	@Test
	void aMoveGoesToTheServerOnlyWhenTheDirectionChanges() {
		game.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);
		game.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);
		game.move(InputSource.XBOX_PAD_1, GameMainConstants.POINT_LEFT);
		game.move(InputSource.XBOX_PAD_1, GameMainConstants.POINT_DOWN);
		game.move(InputSource.XBOX_PAD_1, GameMainConstants.POINT_RIGHT);

		verify(session).move(MoveDirection.UP);
		verify(session).move(MoveDirection.LEFT);
		verify(session).move(MoveDirection.DOWN);
		verify(session).move(MoveDirection.RIGHT);
	}

	/** Le serveur oublie la direction à chaque niveau : tenue, elle est redite, mais pas à chaque battement. */
	@Test
	void aHeldDirectionIsSentAgainEveryTenthOfASecond() {
		for (var beat = 0; beat < 10; beat++) {
			game.move(InputSource.XBOX_PAD_1, GameMainConstants.POINT_UP);
			now += 40;
		}

		// envois à 0, 120, 240 et 360 ms
		verify(session, times(4)).move(MoveDirection.UP);
	}

	@Test
	void aNewGameSendsTheSameDirectionAgain() {
		startPlaying();
		game.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);
		game.receive(List.of(frame(GameStatus.PROGRAM_PRESENTATION, 0), frame(GameStatus.PROGRAM_PRESENTATION, 0),
		        frame(GameStatus.PROGRAM_PRESENTATION, 0)));
		for (var beat = 0; beat < 6; beat++) {
			now += 40;
			game.beat();
		}

		game.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);

		verify(session, times(2)).move(MoveDirection.UP);
	}

	@Test
	void aSpectatorSendsNoMove() {
		when(session.character()).thenReturn(Optional.empty());

		game.move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);

		verify(session, never()).move(MoveDirection.UP);
	}

	@Test
	void aDirectionThatIsNotOneOfTheFourIsIgnored() {
		game.move(InputSource.KEYBOARD_ZQSD, new Position(3, 3));

		verify(session, never()).move(any());
	}

	@Test
	void theTakeoverNoticesAreWrittenForMyCharacter() {
		game.receive(List.of(new ServerMessage.Notice(NoticeCode.GHOST_TAKEN_OVER)));
		game.receive(List.of(new ServerMessage.Notice(NoticeCode.GHOST_RETURNED)));

		verify(messaging).addGhostTakenOver("Krok");
		verify(messaging).addGhostReturned("Krok");
	}

	@Test
	void aSpectatorHasNoNoticeToRead() {
		when(session.character()).thenReturn(Optional.empty());

		game.receive(List.of(new ServerMessage.Notice(NoticeCode.GHOST_TAKEN_OVER)));

		verifyNoInteractions(messaging);
	}

	/** Le serveur est lu par le fil de l'affichage : les photos sont publiées par le fil qui appelle la partie. */
	@Test
	void thePhotosArePublishedByTheThreadThatCallsTheGame() throws InterruptedException {
		var publishers = new ArrayList<Thread>();
		var onTheDisplayThread = new OnlineGame(session, photo -> publishers.add(Thread.currentThread()), messaging,
		        () -> now);
		var display = new Thread(() -> onTheDisplayThread.receive(List.of(layout(), frame(GameStatus.IN_GAME, 1),
		        frame(GameStatus.IN_GAME, 2), frame(GameStatus.IN_GAME, 3))));

		display.start();
		display.join();

		assertThat(publishers).containsExactly(display);
	}
}
