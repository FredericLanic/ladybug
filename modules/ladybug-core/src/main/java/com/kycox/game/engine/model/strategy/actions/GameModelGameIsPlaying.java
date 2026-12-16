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
package com.kycox.game.engine.model.strategy.actions;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.tools.Position;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.engine.message.GameFunMessages;
import com.kycox.game.engine.model.strategy.AbstratGameModel;
import com.kycox.game.engine.model.strategy.IGameModelAction;
import com.kycox.game.tools.GameRandom;
import com.kycox.game.tools.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class GameModelGameIsPlaying extends AbstratGameModel implements IGameModelAction {

	private static final Logger logger = LoggerFactory.getLogger(GameModelGameIsPlaying.class);
	private final Fruits fruits;

	public GameModelGameIsPlaying(GameModelDependencies dependencies, Fruits fruits) {
		super(dependencies);
		this.fruits = fruits;
	}

	@Override
	public void programBeat() {
		if (!currentGameStatus.isGameInPause()) {
			addNewFruit();
			// ***
			caseOfNewLadybugLife();
			// ***
			setBodiesActions();
			// ***
			updateGhostSettings();
			// ***
			caseOfGhostEatLadybug();
			// ***
			manageSuperPower();
			// ***
			caseOfLadybugEatAMegaPoint();
			// ***
			manageScores();
			// ***
			updateScreenBlock();
			// ***
			logGameEvents();
			// ***
			setSoundRequests();
			// ***
			doors.beat();
			// ***
			moveBodies();
			// ***
			checkEndMaze();
			// ***
			addNewFunProgramMessage();
		}
	}

	private void addNewFruit() {
		if (fruits.getActivationPercent() < maze.getPercentageEatenPoint()) {
			logger.info("Fruit {} appears", fruits.getCurrentIdFruit());
			maze.addNewFruit(fruits.getCurrentIdFruit());
			fruits.next();
		}
	}

	private void addNewFunProgramMessage() {
		var addFunMessages = GameRandom.nextInt(1000) > 996;
		if (addFunMessages) {
			gameMessaging.addMessage(
					Utils.randomEnum(GameFunMessages.class).getKey()
			);
		}

	}

	private void caseOfGhostEatLadybug() {
		if (groupGhosts.eatLadybug()) {
			groupGhosts.getGhosts().stream().filter(g -> g.getGhostActions().isEatLadybug())
			        .forEach(g -> logger.info("Ladybug is eaten by {} ({})", g.getName(),
			                g.isComputed() ? "computer" : "human player"));
			deathRule.ladybugsCaught();
			groupGhosts.catchersGainALife();
		}
	}

	private void caseOfLadybugEatAMegaPoint() {
		if (ladybugs.getLadybugs().stream().anyMatch(Ladybug::isEatenAMegaPoint)) {
			logger.info("Ladybug has just eaten a mega point");
			runSuperPowerTimer();
			groupGhosts.setFear(true);
		}
	}

	private void caseOfNewLadybugLife() {
		ladybugs.getLadybugs().forEach(Ladybug::manageNewLife);
		deathRule.beat();
	}

	private void checkEndMaze() {
		if (maze.getNbrBlocksWithPoint() == 0) {
			gameScore.addScore(GameMainConstants.SCORE_END_LEVEL);
			gameScore.initIncrementScore();
			currentGameStatus.setLevelEnd();
		}
	}

	private boolean hasEnoughPointsForANewLife() {
		return gameScore.getIncrementScore() >= gameScore.getNbrPointsForNewLife();
	}

	/**
	 * Sondes de log (étape 3.4) : un message INFO par événement de jeu que la
	 * checklist vérifiait à l'œil. Le robot de test et Claude les retrouvent dans
	 * les logs. Appelée après {@link #manageScores()}, le score affiché est donc à
	 * jour.
	 */
	private void logGameEvents() {
		ladybugs.getLadybugs().forEach(this::logLadybugEvents);
		for (Ghost ghost : groupGhosts.getGhosts()) {
			if (ghost.getGhostActions().isEatenByLadybug()) {
				logger.info("{} is eaten by Ladybug, score {}", ghost.getName(), gameScore.getScore());
			}
			if (ghost.getGhostActions().isToBeTeleported()) {
				logger.info("{} is teleported", ghost.getName());
			}
			// REGENERATED ne dure qu'un battement : le message n'apparaît qu'une fois
			if (ghost.getStatus() == GhostStatus.REGENERATED) {
				logger.info("{} is regenerated at {}", ghost.getName(), blockOf(ghost.getPositionBlock()));
			}
		}
	}

	private void logLadybugEvents(Ladybug l) {
		if (l.isEatenAPoint()) {
			logger.info("Ladybug eats a point at {}, score {}", blockOf(l.getPositionBlock()),
			        gameScore.getScore());
		}
		if (l.hasEatenAFruit()) {
			logger.info("Ladybug eats fruit {}, score {}", l.getEatenAIdRefFruit(), gameScore.getScore());
		}
		if (l.isToBeTeleported()) {
			logger.info("Ladybug is teleported from {}", blockOf(l.getPositionBlock()));
		}
	}

	private static String blockOf(Position block) {
		return "(" + block.x() + "," + block.y() + ")";
	}

	private void manageScores() {
		gameScore.setScoreAndMessages(groupGhosts, ladybugs.getLadybugs(), groupMessages, maze::isHiddenCell);
		groupMessages.removeIfDying();
		// ***
		if (hasEnoughPointsForANewLife()) {
			logger.info("New life for Ladybug");
			gameScore.initIncrementScore();
			// une vie de plus pour chaque Ladybug de joueur encore en jeu
			ladybugs.inPlay().stream().filter(ladybugs::countsLives).forEach(l -> l.setNewLife(true));
		}
	}

	private void manageSuperPower() {
		if (superPowerTimer.isStopping()) {
			groupGhosts.setFlashActive();
		} else if (superPowerTimer.isStopped()) {
			groupGhosts.setFear(false);
		}
	}

	private void moveBodies() {
		ladybugs.pilotComputed(groupGhosts, maze);
		deathRule.moveLadybugs();
		groupGhosts.move(ladybugs, maze);
	}


	/**
	 * Lancement du timer pour le super power de ladybug
	 */
	private void runSuperPowerTimer() {
		logger.info("Super power is up");
		// on force l'arrêt des timers qui ont pu être démarrés dans la partie
		// précédente
		superPowerTimer.forcedStop();
		// on lance le timer
		// IDEA : Il serait bien de d'apporter une notion du temps en fonction du
		// niveau
		superPowerTimer.launch(GameMainConstants.NBR_SECONDS_SUPER_POWER);
	}

	private void setBodiesActions() {
		ladybugs.setActions(maze);
		groupGhosts.setActions(ladybugs, maze);
	}

	private void updateGhostSettings() {
		groupGhosts.updateSettings(currentGameStatus.getNumLevel(), maze);
	}

	private void updateScreenBlock() {
		ladybugs.getLadybugs()
		        .forEach(l -> maze.updateScreenBlock(l.getLadybugActions().getCurrentScreenBlock(),
		                l.isEatenAMegaPoint() || l.isEatenAPoint(), l.hasEatenAFruit()));
	}
}
