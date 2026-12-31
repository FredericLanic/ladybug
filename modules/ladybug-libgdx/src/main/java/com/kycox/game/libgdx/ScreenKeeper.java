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
package com.kycox.game.libgdx;

/** Empêche l'écran de s'éteindre ; chaque plate-forme apporte sa façon de le faire. */
public interface ScreenKeeper {

	void keepOn();

	/** Rend à l'écran sa mise en veille habituelle. */
	void release();

	/** Pour un poste où l'on n'a rien à demander à l'écran. */
	static ScreenKeeper none() {
		return new ScreenKeeper() {
			@Override
			public void keepOn() {
				// sur PC, les touches empêchent déjà la mise en veille
			}

			@Override
			public void release() {
				// rien n'a été retenu
			}
		};
	}
}
