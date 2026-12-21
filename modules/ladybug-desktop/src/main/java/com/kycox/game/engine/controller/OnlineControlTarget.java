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
import com.kycox.game.tools.Position;

/**
 * Les ordres du poste quand il est dans une session du serveur. Pour l'instant seule la salle
 * existe : en sortir quitte la session ; la partie en ligne vient ensuite (7f).
 */
public class OnlineControlTarget implements ControlTarget {
	private final ClientMode mode;

	public OnlineControlTarget(ClientMode mode) {
		this.mode = mode;
	}

	@Override
	public ControlPhase phase() {
		return ControlPhase.ROOM;
	}

	@Override
	public void leaveRoom() {
		mode.leaveOnlineRoom();
	}

	@Override
	public void askToQuitGame() {
		// pas de partie en ligne pour l'instant
	}

	@Override
	public void quitGame() {
		// pas de partie en ligne pour l'instant
	}

	@Override
	public void continueGame() {
		// pas de partie en ligne pour l'instant
	}

	@Override
	public void togglePause() {
		// pas de partie en ligne pour l'instant
	}

	@Override
	public void pauseGame() {
		// pas de partie en ligne pour l'instant
	}

	@Override
	public void resumeGame() {
		// pas de partie en ligne pour l'instant
	}

	@Override
	public void move(InputSource device, Position direction) {
		// la partie en ligne vient ensuite (7f)
	}

	@Override
	public void toggleGhostCamouflage() {
		// le camouflage est réglé par le serveur
	}

	@Override
	public void toggleLitLamp() {
		// la lampe est réglée par le serveur
	}
}
