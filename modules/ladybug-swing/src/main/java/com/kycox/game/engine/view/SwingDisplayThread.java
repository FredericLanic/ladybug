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
package com.kycox.game.engine.view;

import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.online.DisplayThread;

import javax.swing.SwingUtilities;

/** Le fil d'affichage de Swing : celui où arrivent les touches et où l'écran se dessine. */
@GuiComponent
public class SwingDisplayThread implements DisplayThread {
	@Override
	public void execute(Runnable task) {
		SwingUtilities.invokeLater(task);
	}
}
