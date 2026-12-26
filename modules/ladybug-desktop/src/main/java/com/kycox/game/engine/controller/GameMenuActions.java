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

import com.kycox.game.engine.model.GameModel;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuSettings;
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.online.OnlineConnector;
import com.kycox.game.protocol.GameSettings;

import java.util.function.Consumer;

/** Les actions du menu, appliquées au jeu de ce poste. */
@GuiComponent
public class GameMenuActions implements MenuActions {
	private static final int SOLO_LADYBUGS = 1;

	private final GameModel gameModel;

	private final LocalRoom localRoom;

	private final OnlineConnector connector;

	private final ClientMode mode;

	public GameMenuActions(GameModel gameModel, LocalRoom localRoom, OnlineConnector connector, ClientMode mode) {
		this.gameModel = gameModel;
		this.localRoom = localRoom;
		this.connector = connector;
		this.mode = mode;
	}

	/** En solo, un seul Ladybug, et la lampe suit le niveau : le réglage ne concerne que le multijoueur. */
	@Override
	public void playSolo(MenuSettings settings) {
		gameModel.chooseSettings(settings.litLamp(), settings.startLevel(), true);
		gameModel.chooseLadybugCount(SOLO_LADYBUGS);
		gameModel.setMultiPlayers(false);
		gameModel.startGame();
	}

	@Override
	public void playLocalMultiplayer(MenuSettings settings) {
		gameModel.chooseSettings(settings.litLamp(), settings.startLevel(), false);
		gameModel.openLobby();
		localRoom.reopen();
	}

	@Override
	public boolean isOnlineAvailable() {
		return true;
	}

	@Override
	public void createOnline(MenuSettings settings, int expectedPlayers, int ladybugs,
	        Consumer<OnlineProgress> progress) {
		connector.connect(session -> session.createSession(expectedPlayers,
		        new GameSettings(settings.litLamp(), settings.startLevel())), askingForLadybugs(ladybugs, progress));
	}

	/** La création ne dit pas le nombre de Ladybug : il est demandé une fois dans la session. */
	private Consumer<OnlineProgress> askingForLadybugs(int ladybugs, Consumer<OnlineProgress> menuProgress) {
		var entering = enteringTheRoom(menuProgress);
		return progress -> {
			if (progress == OnlineProgress.CONNECTED) {
				connector.session().ifPresent(session -> session.chooseLadybugCount(ladybugs));
			}
			entering.accept(progress);
		};
	}

	@Override
	public void joinOnline(String code, Consumer<OnlineProgress> progress) {
		connector.connect(session -> session.joinSession(code), enteringTheRoom(progress));
	}

	/** Une fois la session entrée, le poste passe dans la salle du serveur ; le menu est prévenu ensuite. */
	private Consumer<OnlineProgress> enteringTheRoom(Consumer<OnlineProgress> menuProgress) {
		return progress -> {
			if (progress == OnlineProgress.CONNECTED) {
				connector.session().ifPresent(mode::enterOnlineRoom);
			}
			menuProgress.accept(progress);
		};
	}

	@Override
	public void leaveRoom() {
		mode.onlineRoom().ifPresentOrElse(room -> quitOnlineRoom(), gameModel::leaveLobby);
	}

	private void quitOnlineRoom() {
		mode.leaveOnlineRoom();
		// la personne a choisi où aller : le menu ne doit pas revenir de lui-même sur « Multijoueur »
		mode.takeClosure();
	}

	@Override
	public void cancelOnline() {
		connector.cancel();
	}

	@Override
	public void quit() {
		gameModel.programForceExit();
	}
}
