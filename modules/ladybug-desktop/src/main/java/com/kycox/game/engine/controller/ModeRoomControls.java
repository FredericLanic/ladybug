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

import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.MenuCommand;

import org.springframework.context.annotation.Primary;

/** La porte de la salle que voient le clavier et les manettes : la salle du poste, ou celle du serveur. */
@GuiComponent
@Primary
public class ModeRoomControls implements RoomControls {
	private final ClientMode mode;
	private final RoomControls local;

	public ModeRoomControls(ClientMode mode, LocalRoomKeys local) {
		this.mode = mode;
		this.local = local;
	}

	private RoomControls current() {
		return mode.onlineRoom().<RoomControls>map(room -> room).orElse(local);
	}

	@Override
	public void apply(InputSource device, MenuCommand command) {
		current().apply(device, command);
	}

	@Override
	public void join(InputSource device) {
		current().join(device);
	}

	@Override
	public void leave(InputSource device) {
		current().leave(device);
	}

	@Override
	public boolean contains(InputSource device) {
		return current().contains(device);
	}

	@Override
	public void launchFromKeyboard() {
		current().launchFromKeyboard();
	}

	@Override
	public void addKeyboardPlayer() {
		current().addKeyboardPlayer();
	}

	@Override
	public void removeLastPlayer() {
		current().removeLastPlayer();
	}
}
