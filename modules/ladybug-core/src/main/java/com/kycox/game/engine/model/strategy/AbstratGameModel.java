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

import java.util.function.Predicate;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.maze.Maze;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.tools.GameRandom;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;
import lombok.Getter;

public class AbstratGameModel {
	@Getter
	protected final CurrentProgramStatus currentGameStatus;
	protected final GameMessaging gameMessaging;
	@Getter
	protected final Score gameScore;
	@Getter
	protected final GhostsGroup groupGhosts;
	@Getter
	protected final GroupMessages groupMessages;
	@Getter
	protected final Ladybug ladybug;
	/** Tous les Ladybug de la partie. */
	protected final LadybugsGroup ladybugs;
	/** Ce qui arrive quand un Ladybug est attrapé. */
	protected final DeathRule deathRule;
	@Getter
	protected final LadybugDying ladybugDying;
	@Getter
	protected final NewSounds newSounds;
	@Getter
	protected final Maze maze;
	/** Mode lampe et style de dessin du niveau (4.5). */
	@Getter
	protected final LevelState levelState;
	/** Les portes du niveau (7 bis.1). */
	protected final Doors doors;
	protected final SuperPowerTimer superPowerTimer;
	/** Actions différées, décomptées en battements par la boucle du jeu (3.5.1b). */
	protected final TickScheduler tickScheduler;

	/**
	 * @param dependencies les objets partagés par tous les états du jeu (étape 8.5c-4)
	 */
	protected AbstratGameModel(GameModelDependencies dependencies) {
		this.currentGameStatus = dependencies.currentGameStatus();
		this.gameMessaging = dependencies.gameMessaging();
		this.gameScore = dependencies.gameScore();
		this.groupGhosts = dependencies.groupGhosts();
		this.groupMessages = dependencies.groupMessages();
		this.ladybug = dependencies.ladybug();
		this.ladybugs = dependencies.ladybugs();
		this.ladybugDying = dependencies.ladybugDying();
		this.newSounds = dependencies.newSounds();
		this.maze = dependencies.maze();
		this.levelState = dependencies.levelState();
		this.doors = dependencies.doors();
		this.superPowerTimer = dependencies.superPowerTimer();
		this.tickScheduler = dependencies.tickScheduler();
		this.deathRule = DeathRule.following(dependencies);
	}

	/**
	 * Paramétrage des fantômes dans le niveau actuel
	 * Initialisation des directions et de la vue de ladybug
	 * suite de l'initialisation du niveau ou quand ladybug meurt
	 */
	protected void continueLevel() {
		deathRule.settleDeaths();
		ladybugs.inPlay()
		        .forEach(l -> l.settingsForNewLevel(currentGameStatus.getNumLevel(), maze.getInitLadybugPos()));
		groupGhosts.setStartLevel(currentGameStatus.getNumLevel(), maze);
		groupGhosts.getGhosts().stream().filter(g -> !g.isComputed())
		        .forEach(gu -> gu.initSpeedIndex(ladybugs.inPlay().stream().findFirst().orElse(ladybug).getSpeedIndex()));
	}

	/**
	 * Prépare le labyrinthe du niveau, puis tire le style de dessin des murs. Le
	 * tirage vient juste après les méga-gommes, comme avant 4.5 : l'ordre des
	 * tirages au hasard ne change pas.
	 */
	protected void prepareMaze(int numLevel, boolean isInGame) {
		maze.setLevelMap(numLevel, isInGame);
		doors.startLevel();
		levelState.drawLevelRendering(isInGame);
	}

	/**
	 * Initialise les variables au lancement du programme
	 */
	protected void initGame() {
		// initialisation du numéro du niveau; incrémenté dans initLevel
		currentGameStatus.setNumLevel(1);
		// utilisé juste pour l'affichage de la fenêtre d'initialisation
		prepareMaze(currentGameStatus.getNumLevel(), currentGameStatus.isInGame());
		ladybugs.getLadybugs().forEach(l -> {
			// 3 vies par défaut
			l.setLeftLifes(GameMainConstants.NBR_INIT_LIFE);
			// aucun Ladybug n'est en vie lors de l'initialisation du jeu
			l.setStatus(LadybugStatus.DEAD);
		});
		// initialise les scores
		gameScore.init();
		// Initialise le groupe de fantôme
		groupGhosts.setNumLevel(GameMainConstants.PRESENTATION_LEVEL);
		// mise de la vitesse du niveau PRESENTATION_LEVEL
		groupGhosts.setInitSpeedsForPresentation(GameMainConstants.PRESENTATION_LEVEL);
		// initialise les positions des fantômes
		groupGhosts.setPositionToRevivorGhostPoint(maze);
		// initialise les fantômes pour la présentation
		groupGhosts.setStatus(GhostStatus.NORMAL);
		// initialise les vies de fantômes
		groupGhosts.setLeftLifes(GameMainConstants.NBR_INIT_LIFE);
	}

	/**
	 * Ajoute des sons en fonction de l'état des fantômes et de ladybug
	 */
	protected void setSoundRequests() {
		var musicOn = GameRandom.nextInt(1000) > 997;
		newSounds.initSounds();

		newSounds.addGameBeginLevel(currentGameStatus.isGameStarting() || currentGameStatus.isLevelStarting());
		newSounds.addMenuMusic(currentGameStatus.isProgramPresentation() && musicOn);
		newSounds.addIntermission(currentGameStatus.isLevelEnding());
		newSounds.addScaredGhost(groupGhosts.hasScaredOrFlashedGhost() && currentGameStatus.isInGame());
		newSounds.addRegeneratedGhost(groupGhosts.hasRegeneratedGhost() && currentGameStatus.isInGame());
		newSounds.addDyingGhost(groupGhosts.hasDyingGhost() && currentGameStatus.isInGame());
		newSounds.addLadybugEatGhost(groupGhosts.getNbrEatenGhosts() > 0 && currentGameStatus.isInGame());
		newSounds.addLadybugEatenAPoint(anyLadybug(Ladybug::isEatenAPoint) && currentGameStatus.isInGame());
		newSounds.addNewLife(anyLadybug(Ladybug::isNewLife) && currentGameStatus.isInGame());
		newSounds.addTeleport(
		        (anyLadybug(Ladybug::isToBeTeleported) || groupGhosts.hasTeleportedGhosts() && currentGameStatus.isInGame()));
		newSounds.addSirenSound(anyLadybug(l -> l.getStatus() == LadybugStatus.NORMAL) && currentGameStatus.isInGame(),
		        maze.getPercentageEatenPoint());
		newSounds.addLadybugIsDying(deathRule.isDyingSoundStarting(), true);
		newSounds.addLaybugEatenFruit(anyLadybug(Ladybug::hasEatenAFruit) && currentGameStatus.isInGame());
	}

	private boolean anyLadybug(Predicate<Ladybug> test) {
		return ladybugs.getLadybugs().stream().anyMatch(test);
	}
}
