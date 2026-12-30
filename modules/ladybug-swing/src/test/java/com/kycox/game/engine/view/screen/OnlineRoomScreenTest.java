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
package com.kycox.game.engine.view.screen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.client.OnlineSession;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.OnlineGame;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage.LadybugSeat;
import com.kycox.game.protocol.ServerMessage.LobbyState;
import com.kycox.game.protocol.ServerMessage.Player;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;

/** La salle d'une session du serveur, dessinée sur un faux écran : les textes, le code et les joueurs. */
class OnlineRoomScreenTest {
	private static final int BLOCKS = 15;
	private static final String ME = "joueur-1";

	private final OnlineGame game = mock(OnlineGame.class);
	private final ClientMode mode = new ClientMode(opened -> game);
	private final OnlineSession session = mock(OnlineSession.class);
	private final LadybugView ladybugView = mock(LadybugView.class);
	private final Graphics2D g2d = mock(Graphics2D.class);
	private final List<String> askedKeys = new ArrayList<>();
	private final ScreenFrame frame;
	private final CharacterViews characters;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final ClickZones clickZones = new ClickZones();
	private final DesktopMenu menu = new DesktopMenu(mock(MenuActions.class), 30);
	private final List<String> copied = new ArrayList<>();
	private long now = 10_000;
	private final CopyFeedback copyFeedback = new CopyFeedback(copiedText -> copied.add(copiedText), () -> now);
	private final OnlineRoomScreen screen;

	OnlineRoomScreenTest() {
		var bundle = mock(LadybugMessagesBundle.class);
		when(bundle.getMessage(anyString())).thenAnswer(call -> {
			String key = call.getArgument(0);
			askedKeys.add(key);
			return key;
		});
		var snapshot = mock(GameSnapshot.class, RETURNS_DEEP_STUBS);
		when(snapshot.maze().nbrBlocksByLine()).thenReturn(BLOCKS);
		when(snapshot.maze().nbrLines()).thenReturn(BLOCKS);
		when(snapshot.ghosts()).thenReturn(List.of());
		frame = ScreenFrame.inWindow(snapshot, null, BLOCKS * GameMainConstants.BLOCK_SIZE, 720);
		var metricsSource = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		text = new CenteredText(MenuLayout.TEXT_FONT, metricsSource::getFontMetrics);
		when(g2d.getFont()).thenReturn(MenuLayout.TEXT_FONT);
		when(g2d.getFontMetrics(any())).thenReturn(metricsSource.getFontMetrics());
		characters = new CharacterViews(null, ladybugView, null);
		messages = new ScreenMessages(bundle);
		screen = new OnlineRoomScreen(mode, characters, text, messages, new CopyRow(text, clickZones, copyFeedback),
		        new RoomMenu(menu, new MenuColumn(text, ladybugView), mock(ChaseStrip.class), text, messages,
		                clickZones, mock(SoundButton.class)),
		        clickZones);
		when(ladybugView.getStaticView(org.mockito.ArgumentMatchers.any()))
		        .thenReturn(new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB));
		when(session.code()).thenReturn(Optional.of("K3M9"));
		when(session.playerName()).thenReturn(Optional.of(ME));
	}

	private static <T> T any() {
		return org.mockito.ArgumentMatchers.any();
	}

	private void inTheRoom(boolean canStart, int countdown, Player... players) {
		var state = new LobbyState(List.of(players), List.of("Ladybug", "Krok"), canStart, 2, 4, countdown,
		        List.of(new LadybugSeat("Ladybug", LadybugColor.RED)));
		when(session.lobby()).thenReturn(Optional.of(state));
		mode.enterOnlineRoom(session);
	}

	private List<String> drawnTexts() {
		var texts = ArgumentCaptor.forClass(String.class);
		verify(g2d, atLeastOnce()).drawString(texts.capture(), anyInt(), anyInt());
		return texts.getAllValues();
	}

	@Test
	void beforeTheServerDescribesTheRoomTheScreenSaysItIsOpening() {
		mode.enterOnlineRoom(session);

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("room.online.opening");
	}

	@Test
	void theChaseIsOnlyShownOnceTheServerHasDescribedTheRoom() {
		mode.enterOnlineRoom(session);
		assertThat(screen.showsChase()).isFalse();

		inTheRoom(true, 0);

		assertThat(screen.showsChase()).isTrue();
	}

	/** Clique sur « − » ou « + » de la ligne des joueurs (0) ou des Ladybug (1), sans lien d'invitation. */
	private boolean clickOnTheSign(int row, boolean plus) {
		var center = BLOCKS * GameMainConstants.BLOCK_SIZE / 2;
		return clickZones.click(center + (plus ? 126 : 26), 361 + 36 * row);
	}

	@Test
	void theRoomOpensInTheWholeMenuWithoutTheSettings() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("menu.solo", "menu.multiplayer.local", "menu.multiplayer.web", "menu.settings",
		        "menu.credits");
		assertThat(askedKeys).doesNotContain("menu.lamp", "menu.start.level");
	}

	@Test
	void theOrganizerChangesThePlayersAndTheLadybugsWithTheMouse() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));
		screen.draw(g2d, frame);

		assertThat(clickOnTheSign(0, true)).isTrue();
		assertThat(clickOnTheSign(0, false)).isTrue();
		assertThat(clickOnTheSign(1, true)).isTrue();
		assertThat(clickOnTheSign(1, false)).isFalse(); // un seul Ladybug : rien à retirer

		verify(session, atLeastOnce()).expectPlayers(anyInt());
		verify(session).chooseLadybugCount(2);
	}

	@Test
	void aGuestCannotChangeTheNumbers() {
		inTheRoom(false, 0, new Player("joueur-0", "Krok", true, true), new Player(ME, "Ladybug", true, false));
		screen.draw(g2d, frame);

		assertThat(clickOnTheSign(0, true)).isFalse();
		assertThat(clickOnTheSign(1, true)).isFalse();
	}

	@Test
	void theNumbersCannotBeChangedDuringTheCountdown() {
		inTheRoom(true, 3, new Player(ME, "Ladybug", true, true));
		screen.draw(g2d, frame);

		assertThat(clickOnTheSign(0, true)).isFalse();
		assertThat(clickOnTheSign(1, true)).isFalse();
	}

	@Test
	void theCodeHasItsOwnFrameAboveTheRestOfTheRoom() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		var oneRowFrameHeight = 52;
		verify(g2d).drawRoundRect(anyInt(), anyInt(), eq(300), eq(oneRowFrameHeight), anyInt(), anyInt());
	}

	@Test
	void theRoomShowsTheCodeAndTheCounts() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(drawnTexts()).contains("K3M9");
		assertThat(askedKeys).contains("room.online.code", "room.players",
		        "room.ladybugs", "room.online.waiting", "room.online.button.ready", "room.play");
	}

	/** Clique sur tous les points de l'écran : ce que copient les boutons, dans l'ordre où on les trouve. */
	private void clickEverywhere() {
		for (var y = 0; y < BLOCKS * GameMainConstants.BLOCK_SIZE; y += 2) {
			for (var x = 0; x < BLOCKS * GameMainConstants.BLOCK_SIZE; x += 4) {
				clickZones.click(x, y);
			}
		}
	}

	private long drawnLines() {
		return org.mockito.Mockito.mockingDetails(g2d).getInvocations().stream()
		        .filter(call -> call.getMethod().getName().equals("drawLine")).count();
	}

	@Test
	void theInvitationLinkIsShownBelowTheCode() {
		when(session.invitation()).thenReturn(Optional.of("https://jeu.exemple.fr/?session=K3M9"));
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(drawnTexts()).contains("K3M9").anyMatch(shown -> shown.startsWith("https://"));
		assertThat(askedKeys).contains("room.online.code", "room.online.invitation");
	}

	@Test
	void withoutAnInvitationOnlyTheCodeIsShown() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(askedKeys).doesNotContain("room.online.invitation");
	}

	@Test
	void aLongLinkIsCutWithAnEllipsisToFitTheRow() {
		var longLink = "https://un-serveur-au-nom-vraiment-tres-long.exemple.fr/?session=K3M9";
		when(session.invitation()).thenReturn(Optional.of(longLink));
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(drawnTexts()).anyMatch(shown -> shown.endsWith("…") && longLink.startsWith(shown.substring(0, shown.length() - 1)))
		        .doesNotContain(longLink);
	}

	@Test
	void theTwoCopyButtonsCopyTheCodeAndTheLink() {
		when(session.invitation()).thenReturn(Optional.of("https://jeu.exemple.fr/?session=K3M9"));
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));
		screen.draw(g2d, frame);

		clickEverywhere();

		assertThat(copied).containsOnly("K3M9", "https://jeu.exemple.fr/?session=K3M9");
	}

	@Test
	void aCopiedButtonShowsTheCheckInsteadOfTheSheetsForOneSecond() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));
		screen.draw(g2d, frame);
		var sheets = drawnLines();
		clickEverywhere();
		org.mockito.Mockito.clearInvocations(g2d);
		screen.draw(g2d, frame);
		var check = drawnLines();
		now += CopyFeedback.CHECK_MILLIS;
		org.mockito.Mockito.clearInvocations(g2d);
		screen.draw(g2d, frame);

		assertThat(check).isLessThan(sheets);
		assertThat(drawnLines()).isEqualTo(sheets);
	}

	@Test
	void aPlayerWithACharacterThatIsNotReadyGetsTheReadyButton() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", false, true));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.online.button.ready")
		        .doesNotContain("room.online.seat.ready", "room.online.seat.waiting", "room.online.waiting");
	}

	@Test
	void aSpectatorIsAskedToChooseACharacter() {
		inTheRoom(false, 0, new Player(ME, null, false, true));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.online.choose").doesNotContain("room.online.button.ready");
	}

	@Test
	void aPlayerNotYetInTheRoomIsAskedToChooseACharacter() {
		inTheRoom(false, 0, new Player("joueur-2", "Krok", false, true));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.online.choose");
	}

	@Test
	void theLadybugOfASeatIsDrawnInTheColorOfTheRoom() {
		var image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		when(ladybugView.getImage(GameMainConstants.POINT_RIGHT, LadybugColor.RED)).thenReturn(image);
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		verify(g2d).drawImage(eq((Image) image), anyInt(), anyInt(), anyInt(), anyInt(), eq(null));
	}

	@Test
	void anotherPlayerThatIsReadyIsShownAsReady() {
		inTheRoom(false, 0, new Player("joueur-2", "Krok", true, false));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.online.seat.ready").doesNotContain("room.online.seat.waiting");
	}

	@Test
	void anotherPlayerThatIsNotReadyIsShownAsWaiting() {
		inTheRoom(false, 0, new Player("joueur-2", "Krok", false, false));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.online.seat.waiting").doesNotContain("room.online.seat.ready");
	}

	@Test
	void theOrganizerWhoCanLaunchClicksPlay() {
		inTheRoom(true, 0, new Player(ME, "Ladybug", true, true));
		screen.draw(g2d, frame);

		assertThat(askedKeys).doesNotContain("room.online.waiting");
		assertThat(clickOnRow(4)).isTrue();

		verify(session).launch();
	}

	@Test
	void aGuestHasNoPlayButton() {
		inTheRoom(false, 0, new Player("joueur-0", "Krok", true, true), new Player(ME, "Ladybug", false, false));

		screen.draw(g2d, frame);

		assertThat(askedKeys).doesNotContain("room.play");
	}

	@Test
	void theReadyButtonConfirmsTheCharacter() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", false, true));
		screen.draw(g2d, frame);

		assertThat(clickOnMyReadyButton()).isTrue();

		verify(session).ready(true);
	}

	@Test
	void aSecondClickOnTheReadyButtonCancels() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));
		screen.draw(g2d, frame);

		assertThat(clickOnMyReadyButton()).isTrue();

		verify(session).ready(false);
	}

	@Test
	void theReadyButtonIsFilledOnceReady() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", false, true));
		screen.draw(g2d, frame);
		var notReady = filledBoxes();
		org.mockito.Mockito.clearInvocations(g2d);
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(filledBoxes()).isEqualTo(notReady + 1);
	}

	private long filledBoxes() {
		return org.mockito.Mockito.mockingDetails(g2d).getInvocations().stream()
		        .filter(call -> call.getMethod().getName().equals("fillRoundRect")).count();
	}

	/** Clique sur le bouton « Prêt », à droite de la ligne de ce poste, seul dans la salle. */
	private boolean clickOnMyReadyButton() {
		return clickZones.click(BLOCKS * GameMainConstants.BLOCK_SIZE / 2 + 95, 325 + 36 * 3);
	}

	@Test
	void theChevronsAskForAnotherCharacter() {
		when(session.character()).thenReturn(Optional.of("Ladybug"));
		inTheRoom(false, 0, new Player(ME, "Ladybug", false, true));
		screen.draw(g2d, frame);
		var center = BLOCKS * GameMainConstants.BLOCK_SIZE / 2;

		assertThat(clickZones.click(center - 104, 433)).isTrue();
		assertThat(clickZones.click(center - 20, 433)).isTrue();

		verify(session, times(2)).chooseCharacter("Krok");
	}

	/** Clique au milieu de la ligne de ce rang, sans lien d'invitation. */
	private boolean clickOnRow(int row) {
		return clickZones.click(BLOCKS * GameMainConstants.BLOCK_SIZE / 2, 325 + 36 * row);
	}

	@Test
	void aRunningCountdownTakesTheFooter() {
		inTheRoom(true, 3, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.online.countdown").doesNotContain("room.online.waiting");
		assertThat(clickOnMyReadyButton()).isFalse(); // « Prêt » grisé pendant le décompte
	}

	@Test
	void aRefusalIsShownInPlaceOfTheHint() {
		when(session.rejection()).thenReturn(Optional.of(RejectionReason.CHARACTER_UNAVAILABLE));
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.online.refused.character").doesNotContain("room.online.waiting");
	}

	@Test
	void everyRefusalHasItsOwnText() {
		inTheRoom(false, 0, new Player(ME, "Ladybug", true, true));
		for (var reason : List.of(RejectionReason.PLAYER_COUNT_REFUSED, RejectionReason.LADYBUG_COUNT_REFUSED,
		        RejectionReason.START_IMPOSSIBLE, RejectionReason.SETTINGS_REFUSED)) {
			when(session.rejection()).thenReturn(Optional.of(reason));
			screen.draw(g2d, frame);
		}

		assertThat(askedKeys).contains("room.online.refused.players", "room.online.refused.ladybugs",
		        "room.online.refused.start", "room.online.refused");
	}

	@Test
	void whileInAnOnlineRoomTheGameScreensShowTheOnlineRoomWhateverTheStatus() {
		var screens = new GameScreens(characters, mock(BodiesDrawing.class), text, messages, mock(GamePopups.class),
		        new LocalPreferences(), new DesktopMenu(mock(MenuActions.class), 30), mock(LocalRoom.class), mode, mock(ChaseStrip.class), new ClickZones(), new CopyFeedback(copiedText -> true, () -> 0L), () -> {});
		var local = screens.screenFor(GameStatus.PROGRAM_PRESENTATION);
		mode.enterOnlineRoom(session);

		var online = screens.screenFor(GameStatus.PROGRAM_PRESENTATION);

		assertThat(local).isNotInstanceOf(OnlineRoomScreen.class);
		assertThat(online).isInstanceOf(OnlineRoomScreen.class);
		assertThat(screens.screenFor(GameStatus.IN_GAME)).isSameAs(online);
	}

	@Test
	void whileTheOnlineGameIsPlayedTheGameScreensFollowTheStatus() {
		var screens = new GameScreens(characters, mock(BodiesDrawing.class), text, messages, mock(GamePopups.class),
		        new LocalPreferences(), new DesktopMenu(mock(MenuActions.class), 30), mock(LocalRoom.class), mode, mock(ChaseStrip.class), new ClickZones(), new CopyFeedback(copiedText -> true, () -> 0L), () -> {});
		mode.enterOnlineRoom(session);
		when(game.isPlaying()).thenReturn(true);

		assertThat(screens.screenFor(GameStatus.IN_GAME)).isNotInstanceOf(OnlineRoomScreen.class);
		assertThat(screens.screenFor(GameStatus.ASK_FORCE_END_GAME)).isNotInstanceOf(OnlineRoomScreen.class);
	}
}
