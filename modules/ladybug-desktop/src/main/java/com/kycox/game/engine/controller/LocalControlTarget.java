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

import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.tools.Position;

import java.util.Optional;

/** Les ordres du poste vont au jeu qui tourne sur ce même poste. */
@GuiComponent
public class LocalControlTarget implements ControlTarget, LocalGameControls {
	private final GameModelForController model;
	/** Les ordres de déplacement vont directement au joueur concerné (5.1). */
	private final PlayerInputs playerInputs;

	public LocalControlTarget(GameModelForController model, PlayerInputs playerInputs) {
		this.model = model;
		this.playerInputs = playerInputs;
	}

	@Override
	public ControlPhase phase() {
		if (model.isProgramLobby()) {
			return ControlPhase.ROOM;
		}
		if (model.isProgramPresentation()) {
			return ControlPhase.MENU;
		}
		if (model.isInGame()) {
			return ControlPhase.GAME;
		}
		if (model.isGameAskForceEndGame()) {
			return ControlPhase.QUIT_QUESTION;
		}
		return ControlPhase.OTHER;
	}

	@Override
	public void askToQuitGame() {
		model.askForceEndGame();
	}

	@Override
	public void quitGame() {
		model.forceStopGame();
	}

	@Override
	public void continueGame() {
		model.setInGame();
	}

	@Override
	public void togglePause() {
		model.setGameInPause();
	}

	@Override
	public void pauseGame() {
		model.pauseGame();
	}

	@Override
	public void resumeGame() {
		model.resumeGame();
	}

	@Override
	public void leaveRoom() {
		model.leaveLobby();
	}

	@Override
	public void move(InputSource device, Position direction) {
		playerInputs.of(device).ifPresent(input -> input.request(direction, device));
	}

	@Override
	public void toggleGhostCamouflage() {
		model.manageGhostCamouflage();
	}

	@Override
	public void toggleLitLamp() {
		model.changeLitLampMode();
	}

	@Override
	public Optional<LocalGameControls> localGame() {
		return Optional.of(this);
	}
}
