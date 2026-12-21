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
import com.kycox.game.tools.Position;

import org.springframework.context.annotation.Primary;

/** La porte des ordres que voient le clavier et les manettes : elle les envoie au jeu du poste ou à la session en ligne. */
@GuiComponent
@Primary
public class ModeControlTarget implements ControlTarget {
	private final ClientMode mode;
	private final ControlTarget local;
	private final ControlTarget online;

	public ModeControlTarget(ClientMode mode, LocalControlTarget local) {
		this.mode = mode;
		this.local = local;
		this.online = new OnlineControlTarget(mode);
	}

	private ControlTarget current() {
		return mode.onlineRoom().isPresent() ? online : local;
	}

	@Override
	public ControlPhase phase() {
		return current().phase();
	}

	@Override
	public void askToQuitGame() {
		current().askToQuitGame();
	}

	@Override
	public void quitGame() {
		current().quitGame();
	}

	@Override
	public void continueGame() {
		current().continueGame();
	}

	@Override
	public void togglePause() {
		current().togglePause();
	}

	@Override
	public void pauseGame() {
		current().pauseGame();
	}

	@Override
	public void resumeGame() {
		current().resumeGame();
	}

	@Override
	public void leaveRoom() {
		current().leaveRoom();
	}

	@Override
	public void move(InputSource device, Position direction) {
		current().move(device, direction);
	}

	@Override
	public void toggleGhostCamouflage() {
		current().toggleGhostCamouflage();
	}

	@Override
	public void toggleLitLamp() {
		current().toggleLitLamp();
	}
}
