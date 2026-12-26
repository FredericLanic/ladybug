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

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.client.GameTransport;
import com.kycox.game.client.OnlineSession;
import com.kycox.game.client.ServerAddress;
import com.kycox.game.engine.controller.RoomPicture.Refusal;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.protocol.ServerMessage.LobbyState;
import com.kycox.game.protocol.ServerMessage.Player;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

/** La salle du serveur, vue du poste : ce qu'elle montre et ce qu'elle demande au serveur. */
class OnlineRoomTest {
	private static final String ME = "joueur-1";
	private static final List<String> CHARACTERS = List.of("Ladybug", "Krok", "Fizz");

	private final MessageCodec codec = new MessageCodec();
	private final List<ClientMessage> sent = new ArrayList<>();
	private boolean closed;
	private final OnlineSession session = new OnlineSession(ServerAddress.of("jeu.exemple.fr"));
	private final OnlineRoom room = new OnlineRoom(session);

	@BeforeEach
	void enterTheSession() {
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
		session.createSession(1, new GameSettings(false, 1));
		receive(new ServerMessage.Welcome(Protocol.VERSION, ME), new ServerMessage.SessionCreated("K3M9"));
		sent.clear();
	}

	private void receive(ServerMessage... messages) {
		for (var message : messages) {
			session.received(codec.encode(message));
		}
		room.refresh();
	}

	private static Player player(String name, String character, boolean ready, boolean organizer) {
		return new Player(name, character, ready, organizer);
	}

	private static LobbyState lobby(boolean canStart, int expected, int countdown, Player... players) {
		return new LobbyState(List.of(players), CHARACTERS, canStart, expected, 4, countdown,
		        List.of(new ServerMessage.LadybugSeat("Ladybug", LadybugColor.BLUE),
		                new ServerMessage.LadybugSeat("Cox", LadybugColor.RED)));
	}

	private void apply(MenuCommand command) {
		room.apply(InputSource.KEYBOARD_ARROWS, command);
	}

	@Test
	void aSpectatorWhoClicksAChevronTakesTheFirstFreeCharacter() {
		receive(lobby(false, 2, 0, player("joueur-0", "Ladybug", false, true), player(ME, null, false, false)));

		room.selectCharacter(1);
		room.selectCharacter(-1);

		assertThat(sent).containsExactly(new ClientMessage.ChooseCharacter("Krok"),
		        new ClientMessage.ChooseCharacter("Krok"));
	}

	@Test
	void aChevronDoesNothingBeforeTheServerDescribesTheRoom() {
		room.selectCharacter(1);

		assertThat(sent).isEmpty();
	}

	@Test
	void theRoomHasNothingToShowBeforeTheServerDescribesIt() {
		assertThat(room.picture()).isEmpty();
	}

	@Test
	void thePictureShowsTheCodeTheSeatsAndTheColors() {
		receive(lobby(true, 2, 0, player(ME, "Ladybug", true, true), player("joueur-2", null, false, false)));

		var picture = room.picture().orElseThrow();

		assertThat(picture.code()).isEqualTo("K3M9");
		assertThat(picture.invitation()).isEqualTo("https://jeu.exemple.fr/?session=K3M9");
		assertThat(picture.seats()).containsExactly(new RoomPicture.Seat(ME, "Ladybug", true, true, true),
		        new RoomPicture.Seat("joueur-2", null, false, false, false));
		assertThat(picture.ladybugCount()).isEqualTo(2);
		assertThat(picture.expectedPlayers()).isEqualTo(2);
		assertThat(picture.ladybugColors()).containsEntry("Cox", LadybugColor.RED);
		assertThat(picture.canLaunch()).isTrue();
	}

	@Test
	void onlyTheOrganizerCanLaunch() {
		receive(lobby(true, 2, 0, player("joueur-0", "Krok", true, true), player(ME, "Ladybug", true, false)));

		assertThat(room.picture().orElseThrow().canLaunch()).isFalse();
	}

	@Test
	void theOrganizerCanChangeTheSettingsBeforeTheCountdown() {
		receive(lobby(false, 2, 0, player(ME, "Ladybug", false, true)));

		assertThat(room.canChangeSettings()).isTrue();
	}

	@Test
	void aGuestCannotChangeTheSettings() {
		receive(lobby(false, 2, 0, player("joueur-0", "Krok", false, true), player(ME, "Ladybug", false, false)));

		assertThat(room.canChangeSettings()).isFalse();
	}

	@Test
	void nobodyChangesTheSettingsDuringTheCountdown() {
		receive(lobby(true, 2, 3, player(ME, "Ladybug", true, true)));

		assertThat(room.canChangeSettings()).isFalse();
	}

	@Test
	void theSettingsCannotBeChangedBeforeTheServerDescribesTheRoom() {
		assertThat(room.canChangeSettings()).isFalse();
	}

	@Test
	void theCountdownIsShown() {
		receive(lobby(true, 2, 3, player(ME, "Ladybug", true, true)));

		assertThat(room.picture().orElseThrow().countdown()).isEqualTo(3);
	}

	@Test
	void aCharacterGivenByTheServerIsNotConfirmedByItself() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", false, true)));

		assertThat(sent).isEmpty();
	}

	@Test
	void joiningWithACharacterThatIsNotReadyAsksToBeReady() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", false, true)));

		room.join(InputSource.KEYBOARD_ZQSD);

		assertThat(sent).containsExactly(new ClientMessage.Ready(true));
	}

	@Test
	void joiningWhenReadyAsksToChange() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", true, true)));

		room.join(InputSource.KEYBOARD_ZQSD);

		assertThat(sent).containsExactly(new ClientMessage.Ready(false));
	}

	@Test
	void mySeatIsTheOneThatIsMine() {
		receive(lobby(false, 2, 0, player("joueur-2", "Krok", false, false), player(ME, null, false, true)));

		assertThat(room.picture().orElseThrow().mySeat()).hasValueSatisfying(seat -> assertThat(seat.playerName()).isEqualTo(ME));
	}

	@Test
	void rightGoesToTheNextFreeCharacterAndSkipsTheOnesHeldByOthers() {
		receive(lobby(false, 2, 0, player(ME, "Ladybug", true, true), player("joueur-2", "Krok", true, false)));
		sent.clear();

		apply(MenuCommand.RIGHT);

		assertThat(sent).containsExactly(new ClientMessage.ChooseCharacter("Fizz"));
	}

	@Test
	void afterTheLastCharacterComesWatchingThenTheFirstAgain() {
		receive(lobby(false, 1, 0, player(ME, "Fizz", true, true)));
		sent.clear();

		apply(MenuCommand.RIGHT);
		receive(lobby(false, 1, 0, player(ME, null, false, true)));
		apply(MenuCommand.RIGHT);

		assertThat(sent).containsExactly(new ClientMessage.ChooseCharacter(null),
		        new ClientMessage.ChooseCharacter("Ladybug"));
	}

	@Test
	void leftFromTheFirstCharacterGoesToWatching() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", true, true)));
		sent.clear();

		apply(MenuCommand.LEFT);

		assertThat(sent).containsExactly(new ClientMessage.ChooseCharacter(null));
	}

	@Test
	void aSpectatorTakesTheLastFreeCharacterGoingLeft() {
		receive(lobby(false, 1, 0, player(ME, null, false, true)));

		apply(MenuCommand.LEFT);

		assertThat(sent).containsExactly(new ClientMessage.ChooseCharacter("Fizz"));
	}

	@Test
	void whenNoOtherCharacterIsFreeNothingIsAsked() {
		receive(new LobbyState(List.of(player(ME, null, false, true)), List.of(), false, 1, 4, 0, List.of()));

		apply(MenuCommand.RIGHT);

		assertThat(sent).isEmpty();
	}

	@Test
	void upAndDownAskForOneLadybugMoreOrLess() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", true, true)));
		sent.clear();

		apply(MenuCommand.UP);
		apply(MenuCommand.DOWN);

		assertThat(sent).containsExactly(new ClientMessage.SetLadybugCount(3), new ClientMessage.SetLadybugCount(1));
	}

	@Test
	void confirmAsksToLaunch() {
		receive(lobby(true, 1, 0, player(ME, "Ladybug", true, true)));
		sent.clear();

		apply(MenuCommand.CONFIRM);
		room.launchFromKeyboard();

		assertThat(sent).containsExactly(new ClientMessage.Start(), new ClientMessage.Start());
	}

	@Test
	void plusAndMinusChangeTheExpectedPlayers() {
		receive(lobby(false, 2, 0, player(ME, "Ladybug", true, true)));
		sent.clear();

		room.addKeyboardPlayer();
		room.removeLastPlayer();

		assertThat(sent).containsExactly(new ClientMessage.ExpectPlayers(3), new ClientMessage.ExpectPlayers(1));
	}

	@Test
	void whenTheCountIsNotChosenYetThePlayersPresentAreTheBase() {
		receive(lobby(false, 0, 0, player(ME, "Ladybug", true, true), player("joueur-2", "Krok", true, false)));
		sent.clear();

		room.addKeyboardPlayer();

		assertThat(sent).containsExactly(new ClientMessage.ExpectPlayers(3));
	}

	@Test
	void joiningAsASpectatorAsksTheFirstFreeCharacter() {
		receive(lobby(false, 1, 0, player(ME, null, false, true), player("joueur-2", "Ladybug", true, false)));

		room.join(InputSource.KEYBOARD_ZQSD);

		assertThat(sent).containsExactly(new ClientMessage.ChooseCharacter("Krok"));
	}

	@Test
	void anUnpluggedDeviceDoesNotRemoveThePersonFromTheRoom() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", true, true)));
		sent.clear();

		room.leave(InputSource.XBOX_PAD_1);

		assertThat(sent).isEmpty();
		assertThat(room.contains(InputSource.XBOX_PAD_1)).isTrue();
	}

	@Test
	void backLeavesTheSessionAndTheServer() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", true, true)));
		sent.clear();

		apply(MenuCommand.BACK);

		assertThat(sent).containsExactly(new ClientMessage.Leave());
		assertThat(closed).isTrue();
		assertThat(room.hasLeft()).isTrue();
	}

	@Test
	void aRefusalIsShownUntilTheNextRequest() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", true, true)));
		receive(new ServerMessage.Rejected(RejectionReason.CHARACTER_UNAVAILABLE));

		assertThat(room.picture().orElseThrow().refusal()).contains(Refusal.CHARACTER_TAKEN);

		apply(MenuCommand.UP);

		assertThat(room.picture().orElseThrow().refusal()).isEmpty();
	}

	@Test
	void everyRefusalReasonHasAPictureCounterpart() {
		receive(lobby(false, 1, 0, player(ME, "Ladybug", true, true)));
		var expected = List.of(RejectionReason.PLAYER_COUNT_REFUSED, RejectionReason.LADYBUG_COUNT_REFUSED,
		        RejectionReason.START_IMPOSSIBLE, RejectionReason.SETTINGS_REFUSED);
		var seen = new ArrayList<Refusal>();
		for (var reason : expected) {
			receive(new ServerMessage.Rejected(reason));
			seen.add(room.picture().orElseThrow().refusal().orElseThrow());
		}

		assertThat(seen).containsExactly(Refusal.PLAYER_COUNT, Refusal.LADYBUG_COUNT, Refusal.CANNOT_START,
		        Refusal.OTHER);
	}

	@Test
	void aCutLinkIsReportedAfterTheLastMessagesAreRead() {
		session.lost();
		room.refresh();

		assertThat(room.isLost()).isTrue();
	}

	@Test
	void disconnectingClosesTheLinkWithoutSayingAnything() {
		room.disconnect();

		assertThat(closed).isTrue();
		assertThat(sent).isEmpty();
	}
}
