package com.kycox.game.engine.model.strategy;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.maze.Maze;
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
import org.springframework.beans.factory.annotation.Autowired;

public class AbstratGameModel {
	@Getter
	@Autowired
	protected CurrentProgramStatus currentGameStatus;
	@Autowired
	protected GameMessaging gameMessaging;
	@Getter
	@Autowired
	protected Score gameScore;
	@Getter
	@Autowired
	protected GhostsGroup groupGhosts;
	@Getter
	@Autowired
	protected GroupMessages groupMessages;
	@Getter
	@Autowired
	protected Ladybug ladybug;
	@Getter
	@Autowired
	protected LadybugDying ladybugDying;
	@Getter
	@Autowired
	protected NewSounds newSounds;
	@Getter
	@Autowired
	protected Maze maze;
	/** Mode lampe et style de dessin du niveau (4.5). */
	@Getter
	@Autowired
	protected LevelState levelState;
	/** Les portes du niveau (7 bis.1). */
	@Autowired
	protected Doors doors;
	@Autowired
	protected SuperPowerTimer superPowerTimer;
	/** Actions différées, décomptées en battements par la boucle du jeu (3.5.1b). */
	@Autowired
	protected TickScheduler tickScheduler;

	/**
	 * Paramêtrage des fantômes dans le niveau actuel
	 * Initialisation des directions et de la vue de ladybug
	 * suite de l'initialisation du niveau ou quand ladybug meurt
	 */
	protected void continueLevel() {
		ladybug.settingsForNewLevel(currentGameStatus.getNumLevel(), maze.getInitLadybugPos());
		groupGhosts.setStartLevel(currentGameStatus.getNumLevel(), maze);
		groupGhosts.getGhosts().stream().filter(g -> !g.isComputed())
		        .forEach(gu -> gu.initSpeedIndex(ladybug.getSpeedIndex()));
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
		// 3 vies par défaut
		ladybug.setLeftLifes(GameMainConstants.NBR_INIT_LIFE);
		// ladybug n'est pas en vie lors de l'initialisation du jeu
		ladybug.setStatus(LadybugStatus.DEAD);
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

		newSounds.addGameBeginLevel(currentGameStatus.isLevelStarting());
		newSounds.addIntermission(
		        currentGameStatus.isProgramPresentation() && musicOn || currentGameStatus.isLevelEnding());
		newSounds.addScaredGhost(groupGhosts.hasScaredOrFlashedGhost() && currentGameStatus.isInGame());
		newSounds.addRegeneratedGhost(groupGhosts.hasRegeneratedGhost() && currentGameStatus.isInGame());
		newSounds.addDyingGhost(groupGhosts.hasDyingGhost() && currentGameStatus.isInGame());
		newSounds.addLadybugEatGhost(groupGhosts.getNbrEatenGhosts() > 0 && currentGameStatus.isInGame());
		newSounds.addLadybugEatenAPoint(ladybug.isEatenAPoint() && currentGameStatus.isInGame());
		newSounds.addNewLife(ladybug.isNewLife() && currentGameStatus.isInGame());
		newSounds.addTeleport(
		        (ladybug.isToBeTeleported() || groupGhosts.hasTeleportedGhosts() && currentGameStatus.isInGame()));
		newSounds.addSirenSound(ladybug.getStatus() == LadybugStatus.NORMAL && currentGameStatus.isInGame(),
		        maze.getPercentageEatenPoint());
		newSounds.addLadybugIsDying(ladybug.getStatus() == LadybugStatus.DYING, !ladybugDying.isInProgress());
		newSounds.addLaybugEatenFruit(ladybug.hasEatenAFruit() && currentGameStatus.isInGame());
	}
}
