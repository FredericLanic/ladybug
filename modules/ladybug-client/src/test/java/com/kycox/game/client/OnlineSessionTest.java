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
package com.kycox.game.client;

import static com.kycox.game.client.Messages.delta;
import static com.kycox.game.client.Messages.frame;
import static com.kycox.game.client.Messages.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

class OnlineSessionTest {

	private static final GameSettings SETTINGS = new GameSettings(false, 1);

	private final MessageCodec codec = new MessageCodec();
	private final List<ClientMessage> sent = new ArrayList<>();
	private boolean closed;
	private final OnlineSession session = new OnlineSession();

	@BeforeEach
	void start() {
		session.start(new GameTransport() {
			@Override
			public void send(String text) {
				sent.add(codec.decodeFromClient(text));
			}

			@Override
			public void close() {
				closed = true;
			}
		});
	}

	private List<ServerMessage> receive(ServerMessage... messages) {
		for (var message : messages) {
			session.received(json(message));
		}
		return session.drain();
	}

	private void welcome() {
		receive(new ServerMessage.Welcome(Protocol.VERSION, "joueur-3"));
	}

	private static ServerMessage.LobbyState lobby() {
		return new ServerMessage.LobbyState(List.of(), List.of(), false, 2, 5, 0, List.of());
	}

	@Test
	void itSaysHelloThenKnowsItsName() {
		assertThat(sent).containsExactly(new ClientMessage.Hello(Protocol.VERSION));
		assertThat(session.place()).isEqualTo(OnlineSession.Place.CONNECTING);
		assertThat(session.playerName()).isEmpty();

		welcome();

		assertThat(session.place()).isEqualTo(OnlineSession.Place.SHARED);
		assertThat(session.playerName()).contains("joueur-3");
	}

	@Test
	void theSharedGameIsIgnored() {
		welcome();

		assertThat(receive(frame(100, List.of()), lobby())).isEmpty();
		assertThat(session.lobby()).isEmpty();
	}

	@Test
	void aCreatedSessionGivesItsCodeItsRoomAndItsFrames() {
		welcome();

		session.createSession(2, SETTINGS);
		welcome();
		var kept = receive(new ServerMessage.SessionCreated("AB23"), lobby(), frame(100, List.of()),
		        delta(900, null));

		assertThat(session.place()).isEqualTo(OnlineSession.Place.SESSION);
		assertThat(session.code()).contains("AB23");
		assertThat(session.lobby()).contains(lobby());
		assertThat(kept).contains(frame(100, List.of()), frame(900, List.of()));
	}

	@Test
	void theRoomTellsWhichCharacterIsOurs() {
		welcome();
		session.joinSession("XY45");
		welcome();
		var others = new ServerMessage.Player("joueur-1", "Krok", true, true);
		assertThat(session.character()).isEmpty();

		receive(room(others, new ServerMessage.Player("joueur-3", null, false, false)));
		assertThat(session.character()).isEmpty();

		receive(room(others, new ServerMessage.Player("joueur-3", "Ladybug", false, false)));
		assertThat(session.character()).contains("Ladybug");
	}

	private static ServerMessage.LobbyState room(ServerMessage.Player... players) {
		return new ServerMessage.LobbyState(List.of(players), List.of(), false, 2, 5, 0, List.of());
	}

	@Test
	void withoutTheServerAddressThereIsNoInvitation() {
		welcome();
		session.createSession(2, SETTINGS);
		welcome();
		receive(new ServerMessage.SessionCreated("AB23"), lobby());

		assertThat(session.code()).contains("AB23");
		assertThat(session.invitation()).isEmpty();
	}

	@Test
	void theInvitationIsThePageOfTheServerWithTheCodeOnceTheSessionIsOpen() {
		var located = new OnlineSession(ServerAddress.of("jeu.exemple.fr"));
		located.start(new GameTransport() {
			@Override
			public void send(String text) {
				// seule la réponse du serveur compte ici
			}

			@Override
			public void close() {
				// rien à fermer
			}
		});
		var welcome = json(new ServerMessage.Welcome(Protocol.VERSION, "joueur-3"));
		located.received(welcome);
		located.drain();
		assertThat(located.invitation()).isEmpty();

		located.createSession(2, SETTINGS);
		located.received(welcome);
		located.received(json(new ServerMessage.SessionCreated("AB23")));
		located.received(json(lobby()));
		located.drain();

		assertThat(located.invitation()).contains("https://jeu.exemple.fr/?session=AB23");
	}

	@Test
	void joiningKeepsTheCodeAsked() {
		welcome();

		session.joinSession(" xy45 ");
		welcome();

		assertThat(session.place()).isEqualTo(OnlineSession.Place.SESSION);
		assertThat(session.code()).contains("XY45");
	}

	@Test
	void aSecondRequestWaitsForTheFirstAnswer() {
		welcome();

		session.createSession(2, SETTINGS);
		session.createSession(2, SETTINGS);
		welcome();

		assertThat(sent).filteredOn(ClientMessage.CreateSession.class::isInstance).hasSize(1);
		assertThat(session.place()).isEqualTo(OnlineSession.Place.SESSION);
	}

	@Test
	void anUnknownCodeLeavesUsOutside() {
		welcome();

		session.joinSession("XY45");
		receive(new ServerMessage.Rejected(RejectionReason.UNKNOWN_SESSION));
		welcome();

		assertThat(session.rejection()).contains(RejectionReason.UNKNOWN_SESSION);
		assertThat(session.place()).isEqualTo(OnlineSession.Place.SHARED);
		assertThat(session.code()).isEmpty();
	}

	@Test
	void aRefusedSettingDoesNotCancelTheSession() {
		welcome();

		session.createSession(2, SETTINGS);
		receive(new ServerMessage.Rejected(RejectionReason.SETTINGS_REFUSED));
		welcome();

		assertThat(session.place()).isEqualTo(OnlineSession.Place.SESSION);
		assertThat(session.rejection()).contains(RejectionReason.SETTINGS_REFUSED);
	}

	@Test
	void aRejectionCanBeForgotten() {
		welcome();
		receive(new ServerMessage.Rejected(RejectionReason.CHARACTER_UNAVAILABLE));

		session.clearRejection();

		assertThat(session.rejection()).isEmpty();
	}

	@Test
	void leavingGoesBackToTheSharedGame() {
		welcome();
		session.joinSession("XY45");
		welcome();
		receive(lobby());

		session.leave();
		welcome();

		assertThat(session.place()).isEqualTo(OnlineSession.Place.SHARED);
		assertThat(session.code()).isEmpty();
		assertThat(session.lobby()).isEmpty();
	}

	@Test
	void eachRequestIsSentAsIs() {
		session.createSession(2, SETTINGS);
		session.leave();
		session.joinSession("XY45");
		session.leave();
		session.chooseCharacter("Ladybug");
		session.ready(true);
		session.expectPlayers(3);
		session.chooseLadybugCount(2);
		session.changeSettings(new GameSettings(true, 3));
		session.launch();
		session.move(MoveDirection.LEFT);

		assertThat(sent).containsExactly(new ClientMessage.Hello(Protocol.VERSION),
		        new ClientMessage.CreateSession(2, SETTINGS), new ClientMessage.Leave(),
		        new ClientMessage.JoinSession("XY45"), new ClientMessage.Leave(), new ClientMessage.ChooseCharacter("Ladybug"), new ClientMessage.Ready(true),
		        new ClientMessage.ExpectPlayers(3), new ClientMessage.SetLadybugCount(2),
		        new ClientMessage.ChangeSettings(new GameSettings(true, 3)), new ClientMessage.Start(),
		        new ClientMessage.Move(MoveDirection.LEFT));
	}

	@Test
	void anUnreadableMessageEndsTheConversation() {
		session.received("pas du JSON");
		session.received(json(lobby()));

		assertThat(session.drain()).isEmpty();
		assertThat(session.isLost()).isTrue();
		assertThat(closed).isTrue();
	}

	@Test
	void theReasonOfARefusalIsReadBeforeTheLoss() {
		session.received(json(new ServerMessage.Rejected(RejectionReason.OUTDATED_PAGE)));
		session.lost();
		assertThat(session.isLost()).isFalse();

		session.drain();

		assertThat(session.rejection()).contains(RejectionReason.OUTDATED_PAGE);
		assertThat(session.isLost()).isTrue();
	}

	@Test
	void aLateDifferenceFromTheLeftGameIsDropped() {
		welcome();
		session.joinSession("XY45");
		welcome();
		receive(frame(100, List.of()));

		session.leave();
		welcome();
		session.joinSession("AB23");
		welcome();

		assertThat(receive(delta(900, null))).isEmpty();
	}

	@Test
	void theNetworkCanBeLostOrLeft() {
		assertThat(session.isLost()).isFalse();

		session.lost();
		session.drain();
		session.disconnect();

		assertThat(session.isLost()).isTrue();
		assertThat(closed).isTrue();
	}
}
