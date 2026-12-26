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

import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.Optional;
import java.util.function.Supplier;

import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.ClipboardPort;
import com.kycox.game.menu.ClipboardReader;

/** Le presse-papiers du système, par Swing : le seul endroit qui sait comment il s'écrit et se lit. */
@GuiComponent
public final class SwingClipboard implements ClipboardPort, ClipboardReader {
	private final Supplier<Clipboard> clipboard;

	public SwingClipboard() {
		this(() -> Toolkit.getDefaultToolkit().getSystemClipboard());
	}

	/** @param clipboard le presse-papiers à utiliser ; un autre que celui du système rend les tests possibles */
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

	@Override
	public Optional<String> read() {
		try {
			return Optional.of((String) clipboard.get().getData(DataFlavor.stringFlavor));
		} catch (UnsupportedFlavorException | IOException | IllegalStateException | HeadlessException
		        | SecurityException unavailable) {
			// vide, autre chose que du texte, ou tenu par un autre programme : rien à coller
			return Optional.empty();
		}
	}
}
