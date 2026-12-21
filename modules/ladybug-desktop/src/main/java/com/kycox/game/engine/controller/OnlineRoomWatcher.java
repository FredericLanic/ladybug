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

import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.OnlineProgress;

/** À chaque réveil de la boucle, lit le serveur et, si la salle se ferme, ramène le menu à l'écran « en ligne ». */
@GuiComponent
public class OnlineRoomWatcher implements OnlinePolling {
	private final ClientMode mode;
	private final DesktopMenu menu;

	public OnlineRoomWatcher(ClientMode mode, DesktopMenu menu) {
		this.mode = mode;
		this.menu = menu;
	}

	@Override
	public void poll() {
		mode.refresh();
		mode.takeClosure().ifPresent(this::showInMenu);
	}

	private void showInMenu(ClientMode.Closure closure) {
		switch (closure) {
		case LEFT -> menu.backToOnlineScreen();
		case LOST -> menu.showProgress(OnlineProgress.UNREACHABLE);
		}
	}
}
