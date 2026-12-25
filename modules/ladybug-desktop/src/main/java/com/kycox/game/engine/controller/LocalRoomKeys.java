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
import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.MenuCommand;

/**
 * Ce que les touches et les manettes font dans la salle du poste : presque rien, elle se règle à la souris. « Retour »
 * ramène au menu, et une manette débranchée perd sa place.
 */
@GuiComponent
public class LocalRoomKeys implements RoomControls {
	private final LocalRoom room;
	private final GameModel gameModel;

	public LocalRoomKeys(LocalRoom room, GameModel gameModel) {
		this.room = room;
		this.gameModel = gameModel;
	}

	@Override
	public void apply(InputSource device, MenuCommand command) {
		if (command == MenuCommand.BACK) {
			gameModel.leaveLobby();
		}
	}

	@Override
	public void leave(InputSource device) {
		room.loseDevice(device);
	}

	@Override
	public boolean contains(InputSource device) {
		return room.contains(device);
	}

	@Override
	public void join(InputSource device) {
		// on entre avec « + », à la souris
	}

	@Override
	public void launchFromKeyboard() {
		// on lance avec « Jouer », à la souris
	}

	@Override
	public void addKeyboardPlayer() {
		// « + » se clique
	}

	@Override
	public void removeLastPlayer() {
		// « − » se clique
	}
}
