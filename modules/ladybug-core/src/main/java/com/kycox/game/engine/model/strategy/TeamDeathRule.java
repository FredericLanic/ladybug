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

import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.score.Score;
import com.kycox.game.maze.Maze;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * La règle à plusieurs Ladybug : la partie ne se fige jamais. Chacun agonise et
 * revient seul, ou reste hors jeu sans vie. Un Ladybug de l'ordinateur revient
 * toujours. La partie finit quand les Ladybug des joueurs n'ont plus de vie.
 */
class TeamDeathRule implements DeathRule {
	private static final Logger logger = LoggerFactory.getLogger(TeamDeathRule.class);

	private final LadybugsGroup ladybugs;
	private final LadybugDying ladybugDying;
	private final CurrentProgramStatus status;
	private final Score score;
	private final Maze maze;

	TeamDeathRule(GameModelDependencies dependencies) {
		this.ladybugs = dependencies.ladybugs();
		this.ladybugDying = dependencies.ladybugDying();
		this.status = dependencies.currentGameStatus();
		this.score = dependencies.gameScore();
		this.maze = dependencies.maze();
	}

	@Override
	public void beat() {
		ladybugs.getLadybugs().forEach(l -> l.lifeBeat(status.getNumLevel(), maze.getInitLadybugPos(),
		        ladybugs.countsLives(l)));
		if (ladybugs.isGameLost()) {
			logger.info("Ladybug lost the game");
			score.setOldScore(score.getScore());
			status.setGameEnd();
		}
	}

	@Override
	public void ladybugsCaught() {
		ladybugs.getLadybugs().stream().filter(Ladybug::isCaught)
		        .forEach(l -> l.startAgony(ladybugDying.getAgonyDuration()));
	}

	@Override
	public void moveLadybugs() {
		ladybugs.getLadybugs().stream().filter(Ladybug::isAllowedToDoActions).forEach(l -> l.move(maze));
	}

	@Override
	public boolean isAgonyScene() {
		return false;
	}

	@Override
	public boolean isDeathScene() {
		return false;
	}

	@Override
	public boolean isDyingSoundStarting() {
		return ladybugs.getLadybugs().stream().anyMatch(Ladybug::isCaught);
	}

	@Override
	public void settleDeaths() {
		ladybugs.getLadybugs().forEach(l -> l.endAgony(ladybugs.countsLives(l)));
	}
}
