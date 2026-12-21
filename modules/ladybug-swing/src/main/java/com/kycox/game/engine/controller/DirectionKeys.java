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
import java.util.Map;
import java.util.Optional;

import com.kycox.game.input.InputSource;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Les trois groupes de touches de déplacement (flèches, ZQSD, IJKL) : à quel groupe
 * appartient une touche, et quelle direction elle donne. Écrit une fois pour le menu,
 * la salle et la partie.
 */
final class DirectionKeys {
	/** Une touche de déplacement : son groupe et sa direction. */
	record Key(InputSource group, MenuCommand direction) {
		/** @return la direction sur le labyrinthe */
		Position point() {
			return POINTS.get(direction);
		}
	}

	private static final Map<MenuCommand, Position> POINTS = Map.of(MenuCommand.UP, GameMainConstants.POINT_UP,
	        MenuCommand.DOWN, GameMainConstants.POINT_DOWN, MenuCommand.LEFT, GameMainConstants.POINT_LEFT,
	        MenuCommand.RIGHT, GameMainConstants.POINT_RIGHT);

	private static final Map<Integer, Key> KEYS = Map.ofEntries(
	        key(KeyEvent.VK_UP, InputSource.KEYBOARD_ARROWS, MenuCommand.UP),
	        key(KeyEvent.VK_DOWN, InputSource.KEYBOARD_ARROWS, MenuCommand.DOWN),
	        key(KeyEvent.VK_LEFT, InputSource.KEYBOARD_ARROWS, MenuCommand.LEFT),
	        key(KeyEvent.VK_RIGHT, InputSource.KEYBOARD_ARROWS, MenuCommand.RIGHT),
	        key(KeyEvent.VK_Z, InputSource.KEYBOARD_ZQSD, MenuCommand.UP),
	        key(KeyEvent.VK_S, InputSource.KEYBOARD_ZQSD, MenuCommand.DOWN),
	        key(KeyEvent.VK_Q, InputSource.KEYBOARD_ZQSD, MenuCommand.LEFT),
	        key(KeyEvent.VK_D, InputSource.KEYBOARD_ZQSD, MenuCommand.RIGHT),
	        key(KeyEvent.VK_I, InputSource.KEYBOARD_IJKL, MenuCommand.UP),
	        key(KeyEvent.VK_K, InputSource.KEYBOARD_IJKL, MenuCommand.DOWN),
	        key(KeyEvent.VK_J, InputSource.KEYBOARD_IJKL, MenuCommand.LEFT),
	        key(KeyEvent.VK_L, InputSource.KEYBOARD_IJKL, MenuCommand.RIGHT));

	private DirectionKeys() {
	}

	private static Map.Entry<Integer, Key> key(int keyCode, InputSource group, MenuCommand direction) {
		return Map.entry(keyCode, new Key(group, direction));
	}

	/** @return la touche de déplacement, ou rien si ce code n'en est pas une */
	static Optional<Key> of(int keyCode) {
		return Optional.ofNullable(KEYS.get(keyCode));
	}
}
