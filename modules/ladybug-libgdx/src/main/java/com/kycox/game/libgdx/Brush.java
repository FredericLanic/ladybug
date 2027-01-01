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

import com.kycox.game.libgdx.scene.Label;

/** Les gestes de base du dessin, en pixels, l'axe vertical vers le bas. Les couleurs sont en 0xRRVVBB. */
interface Brush {
	/** Un trait épais aux bouts arrondis. */
	void line(float x1, float y1, float x2, float y2, float width, int color, float alpha);

	void disc(float x, float y, float radius, int color);

	/** Une image des ressources, centrée en ce point. */
	void image(String path, float x, float y, float alpha);

	/** Un texte centré sur son point, avec son ombre. */
	void text(Label label);
}
