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
package com.kycox.game.spring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.PlayerInputs;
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
	        Ladybug ladybug, LadybugsGroup ladybugs, LadybugDying ladybugDying, NewSounds newSounds, Maze maze, LevelState levelState,
	        Doors doors, SuperPowerTimer superPowerTimer, TickScheduler tickScheduler) {
		return new GameModelDependencies(currentGameStatus, gameMessaging, gameScore, groupGhosts, groupMessages,
		        ladybug, ladybugs, ladybugDying, newSounds, maze, levelState, doors, superPowerTimer, tickScheduler);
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

	/**
	 * Qui joue quel personnage : les comptes sur le serveur, les appareils sur un
	 * poste.
	 *
	 * @param groupGhosts  les fantômes du jeu
	 * @param ladybugs     les Ladybug du jeu
	 * @param playerInputs les boîtes aux lettres des joueurs
	 * @return le registre des joueurs
	 */
	@Bean
	public ConnectedPlayers connectedPlayers(GhostsGroup groupGhosts, LadybugsGroup ladybugs,
	        PlayerInputs playerInputs) {
		return new ConnectedPlayers(groupGhosts, ladybugs, playerInputs);
	}
}
