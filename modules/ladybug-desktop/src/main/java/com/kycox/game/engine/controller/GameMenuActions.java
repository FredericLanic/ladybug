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

import java.util.function.Consumer;

/** Les actions du menu, appliquées au jeu de ce poste. */
@GuiComponent
public class GameMenuActions implements MenuActions {
	private final GameModel gameModel;

	private final LocalRoom localRoom;

	public GameMenuActions(GameModel gameModel, LocalRoom localRoom) {
		this.gameModel = gameModel;
		this.localRoom = localRoom;
	}

	/** En solo, la lampe suit le niveau : le réglage ne concerne que le multijoueur. */
	@Override
	public void playSolo(MenuSettings settings) {
		gameModel.chooseSettings(settings.litLamp(), settings.startLevel(), true);
		gameModel.chooseLadybugCount(settings.ladybugCount());
		gameModel.setMultiPlayers(false);
		gameModel.startGame();
	}

	@Override
	public void playLocalMultiplayer(MenuSettings settings) {
		gameModel.chooseSettings(settings.litLamp(), settings.startLevel(), false);
		gameModel.openLobby();
		localRoom.reopen();
	}

	/** Le jeu en ligne n'est pas encore ouvert depuis le menu (7f). */
	@Override
	public boolean isOnlineAvailable() {
		return false;
	}

	@Override
	public void createOnline(MenuSettings settings, Consumer<OnlineProgress> progress) {
		// branché à la connexion en 7d-3
	}

	@Override
	public void joinOnline(String code, Consumer<OnlineProgress> progress) {
		// branché à la connexion en 7d-3
	}

	@Override
	public void cancelOnline() {
		// branché à la connexion en 7d-3
	}

	@Override
	public void quit() {
		gameModel.programForceExit();
	}
}
