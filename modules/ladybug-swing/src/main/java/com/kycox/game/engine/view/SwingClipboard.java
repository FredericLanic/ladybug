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

import java.awt.GraphicsEnvironment;
import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.util.function.Supplier;

import com.kycox.game.menu.ClipboardPort;

/** Le presse-papiers du système, par Swing : le seul endroit qui sait comment il s'écrit. */
public final class SwingClipboard implements ClipboardPort {
	private final Supplier<Clipboard> clipboard;

	public SwingClipboard() {
		this(() -> Toolkit.getDefaultToolkit().getSystemClipboard());
	}

	/** @param clipboard le presse-papiers à écrire ; un autre que celui du système rend les tests possibles */
	SwingClipboard(Supplier<Clipboard> clipboard) {
		this.clipboard = clipboard;
	}

	@Override
	public boolean copy(String text) {
		try {
			clipboard.get().setContents(new StringSelection(text), null);
			return true;
		} catch (IllegalStateException | HeadlessException | SecurityException unavailable) {
			// un autre programme tient le presse-papiers, ou il n'y en a pas : la coche ne s'affichera pas
			return false;
		}
	}
}
