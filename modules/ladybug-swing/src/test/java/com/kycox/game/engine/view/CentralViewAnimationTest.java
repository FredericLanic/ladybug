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
package com.kycox.game.engine.view;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.awt.Rectangle;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuChase;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.testutil.Snapshots;

/**
 * La poursuite du menu avance d'après l'heure : la vue se redessine d'elle-même, entre deux battements, sur les
 * écrans qui la montrent.
 */
class CentralViewAnimationTest {
	private final LocalPreferences preferences = new LocalPreferences();
	private final CentralView view = spy(new CentralView(mock(GhostView.class), mock(KeyboardController.class),
	        mock(LadybugDyingView.class), mock(LadybugView.class), mock(ScreenBlockView.class),
	        mock(LadybugMessagesBundle.class), preferences, MazeTheme.defaults(), mock(LampVeil.class),
	        new DesktopMenu(mock(MenuActions.class), 30), mock(LocalRoom.class), mock(ClientMode.class)));

	private void show(GameStatus status) {
		var snapshot = Snapshots.inGame(Snapshots.ladybugWithNewLife(false), List.of()).withStatus(status);
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		clearInvocations(view);
	}

	@ParameterizedTest
	@EnumSource(names = { "PROGRAM_STARTING", "PROGRAM_PRESENTATION", "PROGRAM_LOBBY" })
	void theScreensWithTheChaseAreRedrawnBetweenTwoBeats(GameStatus status) {
		show(status);

		view.repaintIfAnimated();

		verify(view).repaint(any(Rectangle.class));
	}

	@Test
	@DisplayName("entre deux battements, seule la bande de la poursuite est redessinée")
	void onlyTheStripIsRedrawn() {
		view.setSize(720, 720);
		show(GameStatus.PROGRAM_PRESENTATION);

		view.repaintIfAnimated();

		var area = ArgumentCaptor.forClass(Rectangle.class);
		verify(view).repaint(area.capture());
		assertThat(area.getValue().width).isEqualTo(720);
		assertThat(area.getValue().height).isEqualTo(MenuChase.STRIP_HEIGHT);
	}

	@Test
	@DisplayName("en partie, seul le battement redessine")
	void theGameIsOnlyRedrawnByItsBeats() {
		show(GameStatus.IN_GAME);

		view.repaintIfAnimated();

		verify(view, never()).repaint(any(Rectangle.class));
	}

	@Test
	@DisplayName("sous l'aide des touches, la poursuite n'est pas montrée")
	void theHelpHidesTheChase() {
		show(GameStatus.PROGRAM_PRESENTATION);
		preferences.setShowHelpForKeys(true);

		view.repaintIfAnimated();

		verify(view, never()).repaint(any(Rectangle.class));
	}

	@Test
	void nothingIsRedrawnBeforeTheFirstBeat() {
		clearInvocations(view);

		view.repaintIfAnimated();

		verify(view, never()).repaint(any(Rectangle.class));
	}
}
