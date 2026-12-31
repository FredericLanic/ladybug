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

import java.util.List;
import java.util.Optional;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/** La direction que demandent les flèches : la dernière enfoncée l'emporte. */
final class ArrowKeys {
	private record Arrow(int key, Position direction) {
	}

	private static final List<Arrow> ARROWS = List.of(new Arrow(Keys.LEFT, GameMainConstants.POINT_LEFT),
	        new Arrow(Keys.RIGHT, GameMainConstants.POINT_RIGHT), new Arrow(Keys.UP, GameMainConstants.POINT_UP),
	        new Arrow(Keys.DOWN, GameMainConstants.POINT_DOWN));

	private Arrow latest;

	/** La direction demandée en ce moment, si une flèche est tenue. */
	Optional<Position> direction() {
		var justPressed = ARROWS.stream().filter(arrow -> Gdx.input.isKeyJustPressed(arrow.key())).findFirst();
		// une frappe brève compte, même déjà relâchée
		if (justPressed.isPresent()) {
			latest = justPressed.get();
		} else if (latest == null || !Gdx.input.isKeyPressed(latest.key())) {
			latest = ARROWS.stream().filter(arrow -> Gdx.input.isKeyPressed(arrow.key())).findFirst().orElse(null);
		}
		return Optional.ofNullable(latest).map(Arrow::direction);
	}
}
