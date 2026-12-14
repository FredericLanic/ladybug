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
package com.kycox.game.engine.model.strategy;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.maze.Maze;

/**
 * La règle à un seul Ladybug : la partie se fige pendant son agonie, puis tout le
 * monde repart du départ (états {@code GameModelLadybugIsDying} et
 * {@code GameModelLadybugIsDead}).
 */
class ClassicDeathRule implements DeathRule {
	private final Ladybug ladybug;
	private final LadybugDying ladybugDying;
	private final Maze maze;

	ClassicDeathRule(GameModelDependencies dependencies) {
		this.ladybug = dependencies.ladybug();
		this.ladybugDying = dependencies.ladybugDying();
		this.maze = dependencies.maze();
	}

	@Override
	public void ladybugsCaught() {
		ladybug.setStatus(LadybugStatus.DYING);
		ladybugDying.initBip();
	}

	@Override
	public void moveLadybugs() {
		ladybug.move(maze);
	}

	@Override
	public boolean isAgonyScene() {
		return ladybug.getStatus() == LadybugStatus.DYING;
	}

	@Override
	public boolean isDeathScene() {
		return ladybug.getStatus() == LadybugStatus.DEAD;
	}

	@Override
	public boolean isDyingSoundStarting() {
		return isAgonyScene() && !ladybugDying.isInProgress();
	}
}
