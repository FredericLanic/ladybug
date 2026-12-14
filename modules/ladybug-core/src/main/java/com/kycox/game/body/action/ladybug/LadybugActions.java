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
package com.kycox.game.body.action.ladybug;

import com.kycox.game.body.action.BodyActions;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.maze.ScreenBlock;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class LadybugActions extends BodyActions {
	private ScreenBlock currentScreenBlock;
	private int eatenAIdRefFruit;
	private boolean eatenAMegaPoint;
	private boolean eatenAPoint;
	/** Un fantôme vient d'attraper ce Ladybug. */
	private boolean caught;
	public LadybugActions() {
		eatenAIdRefFruit = GameMainConstants.NOFRUITID;
	}

	/** Un autre Ladybug a déjà pris ce qu'il y avait sur cette case. */
	public void forgetFood() {
		eatenAPoint = false;
		eatenAMegaPoint = false;
		eatenAIdRefFruit = GameMainConstants.NOFRUITID;
	}

}