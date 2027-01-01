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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.maze.Border;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.action.ladybug.LadybugActions;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.message.GameFunMessages;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.model.strategy.GameModelDependencies;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.testutil.LogCapture;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.GameRandom;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/** Un battement de la partie en cours : les règles appliquées, et les collaborateurs prévenus. */
class GameModelGameIsPlayingTest {
	private final CurrentProgramStatus status = mock(CurrentProgramStatus.class);
	private final GameMessaging messaging = mock(GameMessaging.class);
	private final GhostsGroup ghosts = mock(GhostsGroup.class);
	private final GroupMessages groupMessages = mock(GroupMessages.class);
	private final Ladybug ladybug = mock(Ladybug.class);
	private final LadybugsGroup ladybugs = new LadybugsGroup(List.of(ladybug));
	private final LadybugDying ladybugDying = mock(LadybugDying.class);
	private final NewSounds newSounds = new NewSounds();
	private final Maze maze = mock(Maze.class);
	private final Doors doors = mock(Doors.class);
	private final SuperPowerTimer superPowerTimer = mock(SuperPowerTimer.class);
	private final Fruits fruits = new Fruits();
	private final Score score = new Score(fruits);
	private final ScreenBlock block = new ScreenBlock(0, EnumSet.noneOf(Border.class));
	private final LadybugActions actions = new LadybugActions();
	private final Ghost krok = Ghosts.named("Krok");
	private GameModelGameIsPlaying playing;
	private LogCapture logs;

	@BeforeEach
	void setUp() {
		// graine sans message amusant : le hasard ne perturbe pas les autres vérifications
		GameRandom.reseed(seedWhoseSecondDrawIs(value -> value < 900));
		actions.setCurrentScreenBlock(block);
		var levelState = mock(LevelState.class);
		when(levelState.getLevelMusic()).thenReturn(LevelMusic.JOYFUL_JUNGLE);
		when(ladybug.getLadybugActions()).thenReturn(actions);
		when(ladybug.getPositionBlock()).thenReturn(new Position(2, 3));
		when(ladybug.getStatus()).thenReturn(LadybugStatus.NORMAL);
		when(maze.getNbrBlocksWithPoint()).thenReturn(10);
		when(ghosts.getGhosts()).thenReturn(List.of(krok));
		when(status.getNumLevel()).thenReturn(4);
		when(status.isInGame()).thenReturn(true);
		var dependencies = new GameModelDependencies(status, messaging, score, ghosts, groupMessages, ladybug,
		        ladybugs,
		        ladybugDying, newSounds, maze, levelState, doors, superPowerTimer,
		        mock(TickScheduler.class));
		playing = new GameModelGameIsPlaying(dependencies, fruits);
		logs = LogCapture.of(GameModelGameIsPlaying.class);
	}

	@AfterEach
	void tearDown() {
		logs.close();
	}

	/** Première graine dont le deuxième tirage sur 1000 (celui des messages amusants) convient. */
	private static long seedWhoseSecondDrawIs(Predicate<Integer> wanted) {
		for (var seed = 0L;; seed++) {
			var random = new Random(seed);
			random.nextInt(1000); // premier tirage : la musique
			if (wanted.test(random.nextInt(1000))) {
				return seed;
			}
		}
	}

	@Test
	@DisplayName("en pause, le battement ne fait rien")
	void nothingHappensWhileThePauseLasts() {
		when(status.isGameInPause()).thenReturn(true);

		playing.programBeat();

		verifyNoInteractions(ladybug, ghosts, maze, doors, groupMessages);
	}

	@Test
	@DisplayName("le battement prépare les actions, met à jour les fantômes puis déplace tout le monde")
	void aBeatPlaysTheRulesInOrder() {
		playing.programBeat();

		var order = inOrder(ladybug, ghosts, doors);
		order.verify(ladybug).manageNewLife();
		order.verify(ladybug).setActions(maze);
		order.verify(ghosts).setActions(ladybugs, maze);
		order.verify(ghosts).updateSettings(4, maze);
		order.verify(doors).beat();
		// l'ordinateur choisit la direction de ses Ladybug juste avant qu'ils bougent
		order.verify(ladybug).isComputed();
		order.verify(ladybug).move(maze);
		order.verify(ghosts).move(ladybugs, maze);
		verify(groupMessages).removeIfDying();
	}

	@Test
	@DisplayName("le fruit suivant apparaît quand son pourcentage de gommes est dépassé, pas avant")
	void aFruitAppearsOnlyBeyondItsActivationPercent() {
		var cherry = fruits.getCurrentIdFruit();
		when(maze.getPercentageEatenPoint()).thenReturn(fruits.getActivationPercent());

		playing.programBeat();

		verify(maze, never()).addNewFruit(anyInt());

		when(maze.getPercentageEatenPoint()).thenReturn(fruits.getActivationPercent() + 1);

		playing.programBeat();

		verify(maze).addNewFruit(cherry);
		assertThat(fruits.getCurrentIdFruit()).isNotEqualTo(cherry);
		assertThat(logs.messages()).contains("Fruit " + cherry + " appears");
	}

	@Test
	@DisplayName("touchée par un fantôme, Ladybug commence son agonie")
	void ladybugStartsDyingWhenAGhostEatsHer() {
		krok.getGhostActions().setEatLadybug(true);
		when(ghosts.eatLadybug()).thenReturn(true);

		playing.programBeat();

		verify(ladybug).setStatus(LadybugStatus.DYING);
		verify(ladybugDying).initBip();
		verify(ghosts).catchersGainALife();
		assertThat(logs.messages()).contains("Ladybug is eaten by Krok (computer)");
	}

	@Test
	@DisplayName("le journal dit si le fantôme vainqueur était joué par un humain")
	void theLogSaysWhetherTheGhostWasHuman() {
		krok.setComputed(false);
		krok.getGhostActions().setEatLadybug(true);
		when(ghosts.eatLadybug()).thenReturn(true);

		playing.programBeat();

		assertThat(logs.messages()).contains("Ladybug is eaten by Krok (human player)");
	}

	@Test
	@DisplayName("sans contact avec un fantôme, Ladybug reste en vie")
	void ladybugSurvivesWithoutContact() {
		playing.programBeat();

		verify(ladybug, never()).setStatus(any());
		verify(ladybugDying, never()).initBip();
		verify(ghosts, never()).catchersGainALife();
	}

	@Test
	@DisplayName("une méga-gomme relance le super-pouvoir depuis zéro et effraie les fantômes")
	void aMegaPointStartsTheSuperPower() {
		when(ladybug.isEatenAMegaPoint()).thenReturn(true);

		playing.programBeat();

		var order = inOrder(superPowerTimer, ghosts);
		order.verify(superPowerTimer).forcedStop();
		order.verify(superPowerTimer).launch(GameMainConstants.NBR_SECONDS_SUPER_POWER);
		order.verify(ghosts).setFear(true);
		assertThat(logs.messages()).contains("Super power is up", "Ladybug has just eaten a mega point");
	}

	@Test
	@DisplayName("sans méga-gomme, pas de super-pouvoir")
	void noSuperPowerWithoutAMegaPoint() {
		playing.programBeat();

		verify(superPowerTimer, never()).launch(anyInt());
		verify(ghosts, never()).setFear(anyBoolean());
		verify(ghosts, never()).setFlashActive();
	}

	@Test
	@DisplayName("à la fin du super-pouvoir, les fantômes clignotent")
	void ghostsFlashWhenTheSuperPowerIsEnding() {
		when(superPowerTimer.isStopping()).thenReturn(true);

		playing.programBeat();

		verify(ghosts).setFlashActive();
		verify(ghosts, never()).setFear(anyBoolean());
	}

	@Test
	@DisplayName("le super-pouvoir fini, les fantômes n'ont plus peur")
	void ghostsCalmDownWhenTheSuperPowerStops() {
		when(superPowerTimer.isStopped()).thenReturn(true);

		playing.programBeat();

		verify(ghosts).setFear(false);
		verify(ghosts, never()).setFlashActive();
	}

	@Test
	@DisplayName("la dernière gomme mangée donne le bonus et termine le niveau")
	void theLastPointEndsTheLevel() {
		score.addScore(7);
		when(maze.getNbrBlocksWithPoint()).thenReturn(0);

		playing.programBeat();

		assertThat(score.getScore()).isEqualTo(7 + GameMainConstants.SCORE_END_LEVEL);
		assertThat(score.getIncrementScore()).isZero();
		verify(status).setLevelEnd();
	}

	@Test
	@DisplayName("tant qu'il reste des gommes, le niveau continue")
	void theLevelGoesOnWhilePointsRemain() {
		playing.programBeat();

		verify(status, never()).setLevelEnd();
		assertThat(score.getScore()).isZero();
	}

	@Test
	@DisplayName("à partir du seuil de points, Ladybug gagne une vie et le compteur repart de zéro")
	void aNewLifeIsEarnedAtTheThreshold() {
		score.addScore(GameMainConstants.NBR_POINTS_FOR_NEW_LIFE);

		playing.programBeat();

		verify(ladybug).setNewLife(true);
		assertThat(score.getIncrementScore()).isZero();
		assertThat(logs.messages()).contains("New life for Ladybug");
	}

	@Test
	@DisplayName("un point sous le seuil, pas de vie en plus")
	void noNewLifeBelowTheThreshold() {
		score.addScore(GameMainConstants.NBR_POINTS_FOR_NEW_LIFE - 1);

		playing.programBeat();

		verify(ladybug, never()).setNewLife(anyBoolean());
		assertThat(score.getIncrementScore()).isEqualTo(GameMainConstants.NBR_POINTS_FOR_NEW_LIFE - 1);
	}

	@Test
	@DisplayName("une gomme mangée dans une zone cachée rapporte le bonus")
	void aHiddenPointIsWorthTheBonus() {
		when(ladybug.isEatenAPoint()).thenReturn(true);
		when(maze.isHiddenCell(new Position(2, 3))).thenReturn(true);

		playing.programBeat();

		assertThat(score.getScore()).isEqualTo(GameMainConstants.SCORE_HIDDEN_POINT);
	}

	@Test
	@DisplayName("une gomme mangée est retirée du labyrinthe et inscrite dans le journal")
	void anEatenPointIsRemovedAndLogged() {
		when(ladybug.isEatenAPoint()).thenReturn(true);

		playing.programBeat();

		verify(maze).updateScreenBlock(block, true, false);
		assertThat(logs.messages()).contains("Ladybug eats a point at (2,3), score 1");
		assertThat(newSounds.hasSound(Sounds.LADYBUG_CHOMP)).isTrue();
	}

	@Test
	@DisplayName("une méga-gomme est retirée du labyrinthe comme une gomme")
	void anEatenMegaPointIsRemoved() {
		when(ladybug.isEatenAMegaPoint()).thenReturn(true);

		playing.programBeat();

		verify(maze).updateScreenBlock(block, true, false);
	}

	@Test
	@DisplayName("un fruit mangé est retiré du labyrinthe et inscrit dans le journal")
	void anEatenFruitIsRemovedAndLogged() {
		when(ladybug.hasEatenAFruit()).thenReturn(true);
		when(ladybug.getEatenAIdRefFruit()).thenReturn(1);

		playing.programBeat();

		verify(maze).updateScreenBlock(block, false, true);
		assertThat(logs.messages()).contains("Ladybug eats fruit 1, score " + fruits.getScoreFruitById(1));
	}

	@Test
	@DisplayName("un battement sans rien manger ne retire rien et n'écrit aucun événement")
	void anUneventfulBeatLogsNothing() {
		playing.programBeat();

		verify(maze).updateScreenBlock(block, false, false);
		assertThat(logs.messages()).isEmpty();
	}

	@Test
	@DisplayName("les téléportations, les fantômes mangés et régénérés sont inscrits dans le journal")
	void teleportsAndGhostEventsAreLogged() {
		when(ladybug.isToBeTeleported()).thenReturn(true);
		krok.getGhostActions().setEatenByLadybug(true);
		krok.getGhostActions().setToBeTeleported(true);
		krok.setStatus(GhostStatus.REGENERATED);
		krok.setPosition(new Position(GameMainConstants.BLOCK_SIZE, 2 * GameMainConstants.BLOCK_SIZE));

		playing.programBeat();

		assertThat(logs.messages()).contains("Ladybug is teleported from (2,3)", "Krok is teleported",
		        "Krok is regenerated at (1,2)")
		        .anySatisfy(message -> assertThat(message).startsWith("Krok is eaten by Ladybug, score "));
	}

	@Test
	@DisplayName("de rares battements affichent un message amusant")
	void aRareDrawShowsAFunMessage() {
		GameRandom.reseed(seedWhoseSecondDrawIs(value -> value == 997));

		playing.programBeat();

		var key = ArgumentCaptor.forClass(String.class);
		verify(messaging).addMessage(key.capture());
		assertThat(Arrays.stream(GameFunMessages.values()).map(GameFunMessages::getKey)).contains(key.getValue());
	}

	@Test
	@DisplayName("juste sous le seuil du tirage, aucun message amusant")
	void noFunMessageAtTheThreshold() {
		GameRandom.reseed(seedWhoseSecondDrawIs(value -> value == 996));

		playing.programBeat();

		verify(messaging, never()).addMessage(anyString());
	}
}
