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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.client.OnlineSession;
import com.kycox.game.engine.controller.xboxone.Pad;
import com.kycox.game.engine.controller.xboxone.PadState;
import com.kycox.game.engine.controller.xboxone.XBoxOneControllerManager;
import com.kycox.game.engine.controller.xboxone.XboxRequest;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Les manettes pendant une partie en ligne : le jeu du poste, en sommeil derrière elle, ne bouge pas. */
class XboxOneControllerOnlineTest {
	private final OnlineGame onlineGame = mock(OnlineGame.class);
	private final ClientMode mode = new ClientMode(session -> onlineGame);
	private final GameModelForController localModel = mock(GameModelForController.class);
	private final GameMessaging messaging = mock(GameMessaging.class);
	private final PlayerInputs playerInputs = new PlayerInputs(new LadybugsGroup(List.of(mock(Ladybug.class))),
	        mock(GhostsGroup.class));
	private final XboxRequest firstPad = new XboxRequest();
	private final XboxRequest secondPad = new XboxRequest();
	private final XboxOneController controller = new XboxOneController(
	        new ModeControlTarget(mode, new LocalControlTarget(localModel, playerInputs)),
	        mock(XBoxOneControllerManager.class), messaging, mock(GameProperties.class), new LocalPreferences(),
	        playerInputs, firstPad, secondPad, mock(DesktopMenu.class), mock(RoomControls.class), new ConnectedPads());

	@BeforeEach
	void playOnlineWithTheFirstPad() {
		mode.enterOnlineRoom(mock(OnlineSession.class));
		when(onlineGame.isPlaying()).thenReturn(true);
		playerInputs.assign(Map.of(InputSource.XBOX_PAD_1, PlayerInputs.LADYBUG_NAME));
		read(Pad.connected(), Pad.connected());
	}

	private void read(Pad first, Pad second) {
		read(first.build(), second.build());
	}

	private void read(PadState first, PadState second) {
		firstPad.readCurrentState(first);
		secondPad.readCurrentState(second);
		controller.handleRequests();
	}

	@Test
	void startPausesNothingLocal() {
		read(Pad.connected().start(), Pad.connected());

		verifyNoInteractions(localModel);
	}

	@Test
	void aLostPadIsAnnouncedButPausesNothingLocal() {
		read(PadState.disconnected(), Pad.connected().build());

		verify(messaging).addPadLost(1, PlayerInputs.LADYBUG_NAME);
		verifyNoInteractions(localModel);
	}

	@Test
	void aFreePadTakesTheWaitingCharacterButResumesNothingLocal() {
		read(PadState.disconnected(), Pad.connected().build());

		read(PadState.disconnected(), Pad.connected().a().build());

		assertThat(playerInputs.characterOf(InputSource.XBOX_PAD_2)).contains(PlayerInputs.LADYBUG_NAME);
		verifyNoInteractions(localModel);
	}
}
