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

import java.util.List;

import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;

/**
 * Les manettes branchées en ce moment. {@link XboxOneController} les note à chaque battement ; la salle du poste les lit.
 */
@GuiComponent
public class ConnectedPads {
	private List<InputSource> devices = List.of();

	public void note(List<InputSource> connected) {
		devices = List.copyOf(connected);
	}

	public List<InputSource> devices() {
		return devices;
	}
}
