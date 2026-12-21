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
 * Les ordres du poste quand il est dans une session du serveur : dans la salle, en sortir quitte la
 * session ; pendant la partie, les déplacements partent au serveur et Échap pose la question
 * « quitter ? ». La pause, le camouflage et la lampe ne sont pas à la main de ce poste : la partie
 * est commune.
 */
public class OnlineControlTarget implements ControlTarget {
	private final ClientMode mode;

	public OnlineControlTarget(ClientMode mode) {
		this.mode = mode;
	}

	@Override
	public ControlPhase phase() {
		if (!mode.inOnlineGame()) {
			return ControlPhase.ROOM;
		}
		return game().isQuitAsked() ? ControlPhase.QUIT_QUESTION : ControlPhase.GAME;
	}

	private OnlineGame game() {
		return mode.onlineGame().orElseThrow();
	}

	@Override
	public void leaveRoom() {
		mode.leaveOnlineRoom();
	}

	@Override
	public void askToQuitGame() {
		mode.onlineGame().ifPresent(OnlineGame::askToQuit);
	}

	/** Quitter la partie en ligne quitte aussi la session : le serveur n'a pas de partie à arrêter pour un seul. */
	@Override
	public void quitGame() {
		mode.leaveOnlineRoom();
	}

	@Override
	public void continueGame() {
		mode.onlineGame().ifPresent(OnlineGame::continuePlaying);
	}

	@Override
	public void togglePause() {
		// le serveur ne connaît pas la pause : la partie est commune
	}

	@Override
	public void pauseGame() {
		// le serveur ne connaît pas la pause : la partie est commune
	}

	@Override
	public void resumeGame() {
		// le serveur ne connaît pas la pause : la partie est commune
	}

	@Override
	public void move(InputSource device, Position direction) {
		mode.onlineGame().ifPresent(game -> game.move(device, direction));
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
