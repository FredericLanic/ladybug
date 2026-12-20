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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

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
		verifyNoInteractions(actions);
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
}
