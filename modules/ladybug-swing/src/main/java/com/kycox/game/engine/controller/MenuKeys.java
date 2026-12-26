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

import java.awt.event.KeyEvent;
import java.util.Optional;

import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.ClipboardReader;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuCommand;

/** Les touches du menu d'accueil : elles sont traduites en ordres du menu, ou tapées dans le code de session. */
@GuiComponent
public class MenuKeys {
	private final DesktopMenu menu;
	private final ClipboardReader clipboard;

	public MenuKeys(DesktopMenu menu, ClipboardReader clipboard) {
		this.menu = menu;
		this.clipboard = clipboard;
	}

	/** @return faux si la touche ne concerne pas le menu */
	public boolean handle(KeyEvent e) {
		if (menu.isEnteringCode()) {
			manageCodeKeys(e);
			return true;
		}
		return applyToMenu(e.getKeyCode());
	}

	/**
	 * La saisie du code de session : les lettres et les chiffres remplissent les cases, donc seules les
	 * flèches font tourner la molette (ZQSD et IJKL sont des lettres du code). Ctrl+V (Cmd+V sur Mac) colle un code.
	 */
	private void manageCodeKeys(KeyEvent e) {
		var keyCode = e.getKeyCode();
		if (keyCode == KeyEvent.VK_BACK_SPACE) {
			menu.erase();
			return;
		}
		if (isPasteShortcut(e)) {
			clipboard.read().ifPresent(menu::paste);
			return;
		}
		codeCommandOf(keyCode).ifPresentOrElse(menu::apply, () -> menu.type(e.getKeyChar()));
	}

	/** Ctrl sous Windows et Linux, Cmd (« meta ») sur Mac. */
	private static boolean isPasteShortcut(KeyEvent e) {
		return e.getKeyCode() == KeyEvent.VK_V && (e.isControlDown() || e.isMetaDown());
	}

	private static Optional<MenuCommand> codeCommandOf(int keyCode) {
		return DirectionKeys.of(keyCode).filter(key -> key.group() == InputSource.KEYBOARD_ARROWS)
		        .map(DirectionKeys.Key::direction).or(() -> Optional.ofNullable(switch (keyCode) {
			        case KeyEvent.VK_ENTER -> MenuCommand.CONFIRM;
			        case KeyEvent.VK_ESCAPE -> MenuCommand.BACK;
			        default -> null;
		        }));
	}

	/** @return vrai si la touche est une commande du menu */
	private boolean applyToMenu(int keyCode) {
		var command = menuCommandOf(keyCode);
		command.ifPresent(menu::apply);
		return command.isPresent();
	}

	private static Optional<MenuCommand> menuCommandOf(int keyCode) {
		return DirectionKeys.of(keyCode).map(DirectionKeys.Key::direction).or(() -> Optional.ofNullable(switch (keyCode) {
			case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> MenuCommand.CONFIRM;
			case KeyEvent.VK_ESCAPE, KeyEvent.VK_BACK_SPACE -> MenuCommand.BACK;
			default -> null;
		}));
	}
}
