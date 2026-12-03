/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.engine.maze;

import java.util.EnumSet;
import java.util.Set;

import com.kycox.game.tools.Position;
import com.kycox.game.constant.game.GameMainConstants;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Une case du labyrinthe : ses bordures ({@link Border}), ses indicateurs
 * (gomme, méga-gomme, téléportation, régénération des fantômes…) et sa position.
 *
 * <p>Les bordures sont un {@code EnumSet} ; les autres indicateurs restent des
 * bits dans {@code content}.</p>
 */
@Getter
public class ScreenBlock implements Cloneable {
	private static final int EATEN_POINT = 512;
	private static final int GHOST_REVIVER = 64;
	private static final Logger logger = LoggerFactory.getLogger(ScreenBlock.class);
	private static final int MEGA_POINT = 32;
	private static final int NOT_ACCESSIBLE = 128;
	private static final int POINT = 16;
	private static final int TELEPORTATION = 256;
	/** Les bordures de la case (étape 7C : un ensemble typé, plus des bits). */
	@Getter(AccessLevel.NONE)
	private EnumSet<Border> borders;
	@Setter
	private int content;
	@Setter
	private Position coordinate = GameMainConstants.POINT_ZERO;
	private Position destinationPoint;
	private int idRefFruit;

	/**
	 * @param content les indicateurs de la case (point, accessibilité…), sans les bordures
	 * @param borders les bordures de la case, copiées
	 */
	public ScreenBlock(int content, Set<Border> borders) {
		this.content = content;
		this.borders = borders.isEmpty() ? EnumSet.noneOf(Border.class) : EnumSet.copyOf(borders);
		resetIdRefFruit();
	}

	public void addBorderDown() {
		borders.add(Border.DOWN);
	}

	public void addBorderLeft() {
		borders.add(Border.LEFT);
	}

	public void addBorderRight() {
		borders.add(Border.RIGHT);
	}

	public void addBorderUp() {
		borders.add(Border.UP);
	}

	public void addEatenPoint() {
		content |= EATEN_POINT;
	}

	public void addGhostReviver() {
		content |= GHOST_REVIVER;
	}

	public void addMegaPoint() {
		content |= MEGA_POINT;
	}

	public void addTeleportation(Position destinationPoint) {
		this.destinationPoint = destinationPoint;
		content |= TELEPORTATION;
	}

	@Override
	public ScreenBlock clone() {
		ScreenBlock o = null;
		try {
			o = (ScreenBlock) super.clone();
			o.borders = EnumSet.copyOf(borders);
		} catch (CloneNotSupportedException cnse) {
			logger.error(cnse.getMessage());
		}
		return o;
	}

	public Position getDirectionInDeadEnd() {
		if (!isBorderLeft()) {
			return GameMainConstants.POINT_LEFT;
		}
		if (!isBorderRight()) {
			return GameMainConstants.POINT_RIGHT;
		}
		if (!isBorderUp()) {
			return GameMainConstants.POINT_UP;
		}
		if (!isBorderDown()) {
			return GameMainConstants.POINT_DOWN;
		}
		return GameMainConstants.POINT_ZERO;
	}

	public boolean isBlocked() {
		return getDirectionInDeadEnd().equals(GameMainConstants.POINT_ZERO);
	}

	public boolean isBorderDown() {
		return borders.contains(Border.DOWN);
	}

	public boolean isBorderLeft() {
		return borders.contains(Border.LEFT);
	}

	public boolean isBorderRight() {
		return borders.contains(Border.RIGHT);
	}

	public boolean isBorderUp() {
		return borders.contains(Border.UP);
	}

	public boolean isDeadEnd() {
		var nbrBorders = 0;
		if (isBorderLeft()) {
			nbrBorders++;
		}
		if (isBorderRight()) {
			nbrBorders++;
		}
		if (isBorderUp()) {
			nbrBorders++;
		}
		if (isBorderDown()) {
			nbrBorders++;
		}
		return nbrBorders == 3;
	}

	public boolean isEatenPoint() {
		return (content & EATEN_POINT) != 0;
	}

	public boolean isGhostReviver() {
		return (content & GHOST_REVIVER) != 0;
	}

	public boolean isMegaPoint() {
		return (content & MEGA_POINT) != 0;
	}

	public boolean isNotAccessible() {
		return (content & NOT_ACCESSIBLE) != 0;
	}

	public boolean isPoint() {
		return (content & POINT) != 0;
	}

	public boolean isTeleportation() {
		return (content & TELEPORTATION) != 0;
	}

	public void removeBorderDown() {
		borders.remove(Border.DOWN);
	}

	public void removeBorderLeft() {
		borders.remove(Border.LEFT);
	}

	public void removeBorderRight() {
		borders.remove(Border.RIGHT);
	}

	public void removeBorderUp() {
		borders.remove(Border.UP);
	}

	/**
	 * Remplace les bordures de la case (changement de mur, étape 7 bis).
	 */
	public void setBorders(Set<Border> newBorders) {
		borders = newBorders.isEmpty() ? EnumSet.noneOf(Border.class) : EnumSet.copyOf(newBorders);
	}

	/**
	 * Fait de la case un mur ({@code true}) ou une case libre ({@code false}). Les
	 * bordures ne sont pas touchées : le labyrinthe les recalcule.
	 */
	public void setWall(boolean wall) {
		if (wall) {
			content |= NOT_ACCESSIBLE;
		} else {
			content &= ~NOT_ACCESSIBLE;
		}
	}

	public void removePoint() {
		content &= ~(POINT | MEGA_POINT);
	}

	public void resetIdRefFruit() {
		idRefFruit = GameMainConstants.NOFRUITID;
	}

	public void setIdRefFruit(int id) {
		idRefFruit = id;
	}
}
