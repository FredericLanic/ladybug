package com.kycox.game.spring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.maths.DifficultyScale;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * Assemblage Spring du modèle du jeu (étape 8.5c-4) : les objets que le modèle ne peut plus
 * se faire injecter par Spring lui-même, puisque le cœur ne connaît plus {@code @Autowired}.
 */
@Configuration
public class GameModelConfiguration {

	/**
	 * Les objets partagés par tous les états du jeu.
	 *
	 * @return le regroupement reçu par le constructeur de chaque état
	 */
	@Bean
	public GameModelDependencies gameModelDependencies(CurrentProgramStatus currentGameStatus,
	        GameMessaging gameMessaging, Score gameScore, GhostsGroup groupGhosts, GroupMessages groupMessages,
	        Ladybug ladybug, LadybugDying ladybugDying, NewSounds newSounds, Maze maze, LevelState levelState,
	        Doors doors, SuperPowerTimer superPowerTimer, TickScheduler tickScheduler) {
		return new GameModelDependencies(currentGameStatus, gameMessaging, gameScore, groupGhosts, groupMessages,
		        ladybug, ladybugDying, newSounds, maze, levelState, doors, superPowerTimer, tickScheduler);
	}

	/**
	 * Le mode lampe et le style de dessin du niveau.
	 *
	 * @param difficultyScale l'échelle de difficulté réglée dans le XML
	 * @return l'état du niveau
	 */
	@Bean
	public LevelState levelState(DifficultyScale difficultyScale) {
		return new LevelState(difficultyScale);
	}

	/**
	 * Le salon : les fantômes sont ceux du XML, lus à chaque fois.
	 *
	 * @param ghostsGroup les fantômes du jeu
	 * @return le salon
	 */
	@Bean
	public Lobby lobby(GhostsGroup ghostsGroup) {
		return new Lobby(ghostsGroup);
	}
}
