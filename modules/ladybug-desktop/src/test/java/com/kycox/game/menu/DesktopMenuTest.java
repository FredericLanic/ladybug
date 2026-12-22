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
package com.kycox.game.menu;

import static com.kycox.game.menu.DesktopMenu.Entry.CREDITS;
import static com.kycox.game.menu.DesktopMenu.Entry.LOCAL_MULTIPLAYER;
import static com.kycox.game.menu.DesktopMenu.Entry.SETTINGS;
import static com.kycox.game.menu.DesktopMenu.Entry.SOLO;
import static com.kycox.game.menu.DesktopMenu.Entry.WEB_MULTIPLAYER;
import static com.kycox.game.menu.MenuCommand.BACK;
import static com.kycox.game.menu.MenuCommand.CONFIRM;
import static com.kycox.game.menu.MenuCommand.DOWN;
import static com.kycox.game.menu.MenuCommand.LEFT;
import static com.kycox.game.menu.MenuCommand.RIGHT;
import static com.kycox.game.menu.MenuCommand.UP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

/** La navigation dans le menu d'accueil du poste. */
class DesktopMenuTest {
	private static final int LAST_LEVEL = 30;

	private final MenuActions actions = mock(MenuActions.class);
	private final DesktopMenu menu = new DesktopMenu(actions, LAST_LEVEL, 4);

	private void apply(MenuCommand... commands) {
		for (var command : commands) {
			menu.apply(command);
		}
	}

	private void select(DesktopMenu.Entry entry) {
		while (menu.selectedEntry() != entry) {
			menu.apply(DOWN);
		}
	}

	private void openSettings() {
		select(SETTINGS);
		apply(CONFIRM);
	}

	@Test
	void theMenuOpensOnSolo() {
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
		assertThat(menu.selectedEntry()).isEqualTo(SOLO);
	}

	@Test
	void theCursorGoesAroundAndSkipsTheEntriesNotYetAvailable() {
		apply(DOWN, DOWN);
		assertThat(menu.selectedEntry()).isEqualTo(SETTINGS);
		assertThat(menu.isAvailable(WEB_MULTIPLAYER)).isFalse();

		apply(UP);
		assertThat(menu.selectedEntry()).isEqualTo(LOCAL_MULTIPLAYER);
		apply(UP, UP);
		assertThat(menu.selectedEntry()).isEqualTo(CREDITS);
	}

	@Test
	void soloStartsWithTheChosenSettings() {
		openSettings();
		apply(CONFIRM, DOWN, RIGHT, RIGHT, BACK);
		select(SOLO);

		apply(CONFIRM);

		verify(actions).playSolo(new MenuSettings(true, 3, 1));
	}

	@Test
	void theLocalMultiplayerOpensTheRoomWithTheChosenSettings() {
		select(LOCAL_MULTIPLAYER);

		apply(CONFIRM);

		verify(actions).playLocalMultiplayer(new MenuSettings(false, 1, 1));
	}

	@Test
	void theStartLevelGoesFromTheFirstToTheLastOne() {
		openSettings();
		apply(DOWN, LEFT);
		assertThat(menu.settings().startLevel()).isEqualTo(LAST_LEVEL);

		apply(RIGHT);
		assertThat(menu.settings().startLevel()).isEqualTo(1);
	}

	@Test
	void theLampIsSwitchedWithAnyOfTheValueCommands() {
		openSettings();

		apply(RIGHT);
		assertThat(menu.settings().litLamp()).isTrue();
		apply(LEFT);
		assertThat(menu.settings().litLamp()).isFalse();
	}

	@Test
	void theSettingsAreClosedByBackOrByTheirLastRow() {
		openSettings();
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.SETTINGS);
		apply(BACK);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);

		openSettings();
		apply(UP);
		assertThat(menu.selectedRow()).isEqualTo(DesktopMenu.Row.RETURN);
		apply(LEFT, CONFIRM);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
		assertThat(menu.selectedEntry()).isEqualTo(SETTINGS);
	}

	@Test
	void theCreditsAreClosedByBackOrConfirm() {
		select(CREDITS);
		apply(CONFIRM);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
		apply(DOWN, BACK);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);

		apply(CONFIRM, CONFIRM);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
		verify(actions, never()).quit();
		verify(actions, never()).playSolo(any());
	}

	@Test
	void theLadybugCountGoesRoundFromOneToTheMaximum() {
		openSettings();
		apply(DOWN, DOWN);
		assertThat(menu.selectedRow()).isEqualTo(DesktopMenu.Row.LADYBUG_COUNT);

		apply(LEFT);
		assertThat(menu.settings().ladybugCount()).isEqualTo(4);
		apply(RIGHT, RIGHT);
		assertThat(menu.settings().ladybugCount()).isEqualTo(2);
	}

	@Test
	void theGameIsLeftByBackOnTheMainScreen() {
		apply(BACK);

		verify(actions).quit();
	}

	// --- en ligne

	private void openOnline() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		select(WEB_MULTIPLAYER);
		apply(CONFIRM);
	}

	private void openCodeScreen() {
		openOnline();
		apply(DOWN, CONFIRM);
	}

	@Test
	void theWebEntryIsChosenOnlyWhenThePostCanConnect() {
		assertThat(menu.isAvailable(WEB_MULTIPLAYER)).isFalse();

		when(actions.isOnlineAvailable()).thenReturn(true);

		assertThat(menu.isAvailable(WEB_MULTIPLAYER)).isTrue();
		select(WEB_MULTIPLAYER);
		assertThat(menu.selectedEntry()).isEqualTo(WEB_MULTIPLAYER);
	}

	@Test
	void confirmingTheWebEntryOpensTheOnlineScreenOnCreate() {
		openOnline();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.CREATE);
	}

	@Test
	void theEntriesFollowThePageWithTheLocalGameAfterMultiplayer() {
		assertThat(DesktopMenu.Entry.values()).containsExactly(SOLO, WEB_MULTIPLAYER, LOCAL_MULTIPLAYER, SETTINGS,
		        CREDITS);
	}

	@Test
	void theOnlineCursorGoesBetweenTheTwoFrames() {
		openOnline();

		apply(DOWN);
		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.JOIN);
		apply(DOWN);
		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.CREATE);
		apply(UP);
		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.JOIN);
	}

	@Test
	void leftAndRightChangeThePlayersOfTheNewSessionAround() {
		openOnline();
		assertThat(menu.onlinePlayers()).isEqualTo(2);

		apply(RIGHT, RIGHT);
		assertThat(menu.onlinePlayers()).isEqualTo(4);
		apply(RIGHT);
		assertThat(menu.onlinePlayers()).isEqualTo(1);
		apply(LEFT);
		assertThat(menu.onlinePlayers()).isEqualTo(DesktopMenu.MAX_ONLINE_PLAYERS);
	}

	@Test
	void clickingThePlayersChoosesTheFrameAndTakesTheNextNumber() {
		openOnline();
		apply(DOWN);

		menu.clickPlayers();

		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.CREATE);
		assertThat(menu.onlinePlayers()).isEqualTo(3);
	}

	@Test
	void clickingTheCodeFieldSendsTheLettersToTheCode() {
		openOnline();
		assertThat(menu.isEnteringCode()).isFalse();

		menu.clickCode();

		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.JOIN);
		assertThat(menu.isEnteringCode()).isTrue();
	}

	@Test
	void thePlayersAndCodeClicksAreIgnoredWhileTheFramesAreClosed() {
		menu.clickPlayers();
		menu.clickCode();

		assertThat(menu.onlinePlayers()).isEqualTo(2);
		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.CREATE);
	}

	@Test
	void backLeavesTheOnlineFrames() {
		openOnline();

		apply(BACK);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void theCodeIsTypedStraightIntoItsFrameAndJoinSendsItWhenComplete() {
		openOnline();
		apply(DOWN);
		"k3m9".chars().forEach(letter -> menu.type((char) letter));
		apply(LEFT, RIGHT);

		apply(CONFIRM);

		verify(actions).joinOnline(eq("K3M9"), any());
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_STATUS);
	}

	@Test
	void joinWithAnIncompleteCodeOpensTheLetterByLetterEntryKeepingWhatWasTyped() {
		openOnline();
		apply(DOWN);
		menu.type('A');

		apply(CONFIRM);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_CODE);
		assertThat(menu.code().cells()).startsWith("A");
		verify(actions, never()).joinOnline(any(), any());
	}

	@Test
	void openingTheFramesAgainStartsWithAnEmptyCode() {
		openOnline();
		apply(DOWN);
		menu.type('A');
		apply(BACK);

		apply(CONFIRM);

		assertThat(menu.code().cells()).isEqualTo("____");
	}

	@Test
	void clickingAnotherEntryClosesTheFramesAndOpensThatEntry() {
		openOnline();

		menu.click(CREDITS);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
	}

	@Test
	void clickingMultiplayerAgainOnlyClosesTheFrames() {
		openOnline();

		menu.click(WEB_MULTIPLAYER);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
		verify(actions, never()).createOnline(any(), anyInt(), any());
	}

	@Test
	void clickingAnUnavailableEntryWhileTheFramesAreOpenKeepsThem() {
		openOnline();
		when(actions.isOnlineAvailable()).thenReturn(false);

		menu.click(WEB_MULTIPLAYER);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
	}

	@Test
	void hoveringTheEntriesWhileTheFramesAreOpenChangesNothing() {
		openOnline();

		menu.hover(CREDITS);

		assertThat(menu.selectedEntry()).isEqualTo(WEB_MULTIPLAYER);
	}

	@Test
	void createAsksForASessionWithTheChosenSettings() {
		openOnline();

		apply(CONFIRM);

		verify(actions).createOnline(eq(menu.settings()), eq(2), any());
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_STATUS);
		assertThat(menu.progress()).isEqualTo(OnlineProgress.CONNECTING);
	}

	@Test
	void joinOpensAnEmptyCode() {
		openCodeScreen();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_CODE);
		assertThat(menu.isEnteringCode()).isTrue();
		assertThat(menu.code().cells()).isEqualTo("____");
	}

	@Test
	void anIncompleteCodeIsNotSent() {
		openCodeScreen();
		menu.type('A');
		menu.type('B');

		apply(CONFIRM);

		verify(actions, never()).joinOnline(any(), any());
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_CODE);
	}

	@Test
	void aCompleteCodeIsSentAndTheScreenWaits() {
		openCodeScreen();
		"k3m9".chars().forEach(letter -> menu.type((char) letter));

		apply(CONFIRM);

		verify(actions).joinOnline(eq("K3M9"), any());
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_STATUS);
	}

	@Test
	void theWheelCommandsReachTheCode() {
		openCodeScreen();

		apply(UP, UP, RIGHT, DOWN);

		assertThat(menu.code().cells()).isEqualTo("B9__");
	}

	@Test
	void eraseTakesTheLastLetterBack() {
		openCodeScreen();
		menu.type('A');

		menu.erase();

		assertThat(menu.code().cells()).isEqualTo("____");
	}

	@Test
	void lettersAndEraseAreIgnoredOutsideTheCodeScreen() {
		menu.type('A');
		menu.erase();

		assertThat(menu.isEnteringCode()).isFalse();
		assertThat(menu.code().cells()).isEqualTo("____");
	}

	@Test
	void backFromTheCodeGoesToTheOnlineScreen() {
		openCodeScreen();

		apply(BACK);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
	}

	@Test
	void theProgressReportedByTheConnectionIsShown() {
		openOnline();
		apply(CONFIRM);

		menu.showProgress(OnlineProgress.WRONG_ACCESS_CODE);

		assertThat(menu.progress()).isEqualTo(OnlineProgress.WRONG_ACCESS_CODE);
	}

	@Test
	void aFailureIsClosedWithConfirm() {
		openOnline();
		apply(CONFIRM);
		menu.showProgress(OnlineProgress.UNREACHABLE);

		apply(CONFIRM);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
		verify(actions, never()).cancelOnline();
	}

	@Test
	void confirmDoesNotCloseAConnectionStillInProgress() {
		openOnline();
		apply(CONFIRM);

		apply(CONFIRM);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_STATUS);
	}

	@Test
	void backAbandonsTheConnection() {
		openOnline();
		apply(CONFIRM);

		apply(BACK);

		verify(actions).cancelOnline();
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
	}

	@Test
	void aLateAnswerAfterAbandoningChangesNothing() {
		openOnline();
		apply(CONFIRM, BACK);

		menu.showProgress(OnlineProgress.CONNECTED);

		assertThat(menu.progress()).isEqualTo(OnlineProgress.CONNECTING);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
	}

	@Test
	void everyFailureIsAFailureButNotTheProgressStates() {
		assertThat(OnlineProgress.CONNECTING.isFailure()).isFalse();
		assertThat(OnlineProgress.CONNECTED.isFailure()).isFalse();
		assertThat(OnlineProgress.OUTDATED.isFailure()).isTrue();
		assertThat(OnlineProgress.SERVER_FULL.isFailure()).isTrue();
	}

	@Test
	void hoveringAnAvailableEntryChoosesItWithoutOpeningIt() {
		menu.hover(CREDITS);

		assertThat(menu.selectedEntry()).isEqualTo(CREDITS);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void hoveringAnUnavailableEntryChangesNothing() {
		when(actions.isOnlineAvailable()).thenReturn(false);

		menu.hover(WEB_MULTIPLAYER);
		menu.click(WEB_MULTIPLAYER);

		assertThat(menu.selectedEntry()).isEqualTo(SOLO);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void clickingAnEntryChoosesAndOpensIt() {
		menu.click(CREDITS);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
		menu.clickReturnOnCredits();
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void clickingSoloStartsAGameLikeTheKeyboardDoes() {
		menu.click(SOLO);

		verify(actions).playSolo(any());
	}

	@Test
	void clickingOnTheSettingsRowsChoosesThemAndChangesTheirValue() {
		menu.click(SETTINGS);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.SETTINGS);

		menu.click(DesktopMenu.Row.START_LEVEL);
		assertThat(menu.selectedRow()).isEqualTo(DesktopMenu.Row.START_LEVEL);
		assertThat(menu.settings().startLevel()).isEqualTo(2);
		menu.hover(DesktopMenu.Row.LADYBUG_COUNT);
		assertThat(menu.selectedRow()).isEqualTo(DesktopMenu.Row.LADYBUG_COUNT);
		assertThat(menu.settings().ladybugCount()).isEqualTo(1);
		menu.click(DesktopMenu.Row.RETURN);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void clickingOnTheOnlineRowsChoosesAndOpensThem() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		menu.click(WEB_MULTIPLAYER);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);

		menu.hover(DesktopMenu.OnlineEntry.JOIN);
		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.JOIN);
		menu.click(DesktopMenu.OnlineEntry.JOIN);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE_CODE);
	}

	@Test
	void aClickMeantForAnotherScreenIsIgnored() {
		menu.click(CREDITS);

		menu.click(SOLO);
		menu.hover(DesktopMenu.Row.RETURN);
		menu.click(DesktopMenu.Row.RETURN);
		menu.hover(DesktopMenu.OnlineEntry.JOIN);
		menu.click(DesktopMenu.OnlineEntry.JOIN);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
		verify(actions, never()).playSolo(any());
	}

	@Test
	void clickingTheCreditsReturnOutsideTheCreditsDoesNothing() {
		menu.clickReturnOnCredits();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void theRoomSettingsOpenAndCloseWithTheMouse() {
		assertThat(menu.isRoomSettingsOpen()).isFalse();

		menu.toggleRoomSettings();
		assertThat(menu.isRoomSettingsOpen()).isTrue();

		menu.toggleRoomSettings();
		assertThat(menu.isRoomSettingsOpen()).isFalse();
	}

	@Test
	void clickingARoomRowChangesItsValueAndTellsTheRoom() {
		menu.clickRoomRow(DesktopMenu.Row.LIT_LAMP);
		menu.clickRoomRow(DesktopMenu.Row.START_LEVEL);

		assertThat(menu.settings()).isEqualTo(new MenuSettings(true, 2, 1));
		verify(actions).changeRoomSettings(new MenuSettings(true, 1, 1));
		verify(actions).changeRoomSettings(new MenuSettings(true, 2, 1));
	}

	@Test
	void theLadybugCountAndReturnRowsAreNotRoomSettings() {
		menu.clickRoomRow(DesktopMenu.Row.LADYBUG_COUNT);
		menu.clickRoomRow(DesktopMenu.Row.RETURN);

		assertThat(menu.settings()).isEqualTo(new MenuSettings(false, 1, 1));
		verify(actions, never()).changeRoomSettings(any());
	}

	@Test
	void leavingTheRoomClosesItsSettings() {
		menu.toggleRoomSettings();

		menu.backToOnlineScreen();

		assertThat(menu.isRoomSettingsOpen()).isFalse();
	}

	@Test
	void clickingSettingsAgainClosesTheSettings() {
		openSettings();

		menu.click(SETTINGS);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void clickingAnotherEntryWhileTheSettingsAreOpenClosesThemThenOpensIt() {
		openSettings();

		menu.click(CREDITS);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
	}
}
