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
package com.kycox.game.libgdx.scene;

import static com.kycox.game.tools.GameMainConstants.POINT_DOWN;
import static com.kycox.game.tools.GameMainConstants.POINT_LEFT;
import static com.kycox.game.tools.GameMainConstants.POINT_UP;

import java.util.List;
import java.util.Locale;

import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.tools.Position;

/** Les chemins des images, dans les ressources du cœur et, pour Ladybug, de la page web. */
final class ImagePaths {
	static final String TELEPORTATION = "images/Teleportation.png";
	static final String HAT = "images/ghosts/hat/Hat.png";
	static final String GREY = "images/ghosts/color/grey.png";
	static final String GREY_CAMOUFLAGE = "images/ghosts/color/greyCamouflage.png";
	static final String CAMOUFLAGE = "images/ghosts/color/camouflage.png";
	/** Dans l'ordre des numéros de {@code Fruits}. */
	private static final List<String> FRUITS = List.of("cherry", "cherry", "pretzel", "orange", "strawberry", "apple",
	        "pear", "banana");

	private ImagePaths() {
	}

	static String fruit(int id) {
		return "images/fruits/" + FRUITS.get(id) + ".png";
	}

	static String ghost(GhostColor color) {
		return "images/ghosts/color/" + color.name().toLowerCase(Locale.ROOT) + ".png";
	}

	static String eyes(Position direction) {
		return "images/ghosts/eyes/" + eyesSide(direction) + "Eyes.png";
	}

	/** La droite et la gauche d'abord, le haut par défaut. */
	static String ladybug(LadybugColor color, String pose, Position direction) {
		return "ladybug/" + color.name().toLowerCase(Locale.ROOT) + "/" + pose + "-" + ladybugSide(direction) + ".png";
	}

	private static String eyesSide(Position direction) {
		if (direction.x() < 0) {
			return "Left";
		}
		if (direction.y() == POINT_DOWN.y()) {
			return "Down";
		}
		return direction.y() == POINT_UP.y() ? "Up" : "Right";
	}

	private static String ladybugSide(Position direction) {
		if (direction.x() != 0) {
			return direction.x() == POINT_LEFT.x() ? "left" : "right";
		}
		return direction.y() > 0 ? "down" : "up";
	}
}
