package com.kycox.game.engine.model.strategy;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/**
 * Les objets que partagent tous les états du jeu (étape 8.5c-4) : le statut du programme,
 * les messages, le score, les personnages, le labyrinthe, les sons, les portes et les
 * horloges.
 *
 * <p>Ils étaient injectés un à un dans {@link AbstratGameModel} par Spring. Les regrouper
 * dans un seul objet évite que chacun des états du jeu reçoive treize paramètres, et le
 * cœur n'a plus besoin de Spring pour les assembler.
 *
 * @param currentGameStatus le statut du programme et de la partie
 * @param gameMessaging     les messages affichés au joueur
 * @param gameScore         le score
 * @param groupGhosts       les fantômes
 * @param groupMessages     les messages de points qui montent à l'écran
 * @param ladybug           Ladybug
 * @param ladybugDying      l'agonie de Ladybug
 * @param newSounds         les sons demandés au battement
 * @param maze              le labyrinthe
 * @param levelState        le mode lampe et le style de dessin du niveau (4.5)
 * @param doors             les portes du niveau (7 bis.1)
 * @param superPowerTimer   le super-pouvoir
 * @param tickScheduler     les actions différées, décomptées en battements (3.5.1b)
 */
public record GameModelDependencies(CurrentProgramStatus currentGameStatus, GameMessaging gameMessaging,
        Score gameScore, GhostsGroup groupGhosts, GroupMessages groupMessages, Ladybug ladybug,
        LadybugDying ladybugDying, NewSounds newSounds, Maze maze, LevelState levelState, Doors doors,
        SuperPowerTimer superPowerTimer, TickScheduler tickScheduler) {
}
