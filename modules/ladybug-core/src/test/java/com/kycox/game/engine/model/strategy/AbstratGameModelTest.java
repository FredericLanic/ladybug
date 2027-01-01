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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.CurrentProgramStatus;
import com.kycox.game.engine.model.Doors;
import com.kycox.game.engine.model.LevelState;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.repo.LevelRepository;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.GameRandom;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/** Ce que partagent les états du jeu : préparer le labyrinthe, remettre les personnages et choisir les sons. */
class AbstratGameModelTest {
	private final CurrentProgramStatus status = new CurrentProgramStatus(mock(LevelRepository.class));
	private final Score score = mock(Score.class);
	private final GhostsGroup ghosts = mock(GhostsGroup.class);
	private final Ladybug ladybug = mock(Ladybug.class);
	private final LadybugDying ladybugDying = mock(LadybugDying.class);
	private final NewSounds newSounds = new NewSounds();
	private final Maze maze = mock(Maze.class);
	private final LevelState levelState = mock(LevelState.class);
	private final Doors doors = mock(Doors.class);
	private AbstratGameModel model;

	@BeforeEach
	void setUp() {
		GameRandom.reseed(seedWithoutMusic());
		model = new AbstratGameModel(new GameModelDependencies(status, mock(GameMessaging.class), score, ghosts,
		        mock(GroupMessages.class), ladybug, new LadybugsGroup(List.of(ladybug)), ladybugDying, newSounds, maze, levelState, doors,
		        mock(SuperPowerTimer.class), mock(TickScheduler.class)));
		when(ladybug.getStatus()).thenReturn(LadybugStatus.DEAD);
		when(levelState.getLevelMusic()).thenReturn(LevelMusic.SKY_BLUE_STREET);
	}

	/** Une graine dont le premier tirage ne déclenche pas la musique de la présentation. */
	private static long seedWithoutMusic() {
		var seed = 0L;
		while (new Random(seed).nextInt(1000) > 997) {
			seed++;
		}
		return seed;
	}

	private static long seedWithDraw(int wanted) {
		var seed = 0L;
		while (new Random(seed).nextInt(1000) != wanted) {
			seed++;
		}
		return seed;
	}

	@Test
	@DisplayName("préparer le labyrinthe charge le niveau, puis les portes, puis tire le dessin des murs")
	void preparingTheMazeKeepsTheDrawOrder() {
		model.prepareMaze(7, true);

		var order = inOrder(maze, doors, levelState);
		order.verify(maze).setLevelMap(7, true);
		order.verify(doors).startLevel();
		order.verify(levelState).drawLevelRendering(true);
	}

	@Test
	@DisplayName("au lancement, la présentation commence au niveau 1, Ladybug morte et les fantômes à leur point de départ")
	void theGameStartsFromScratch() {
		status.setNumLevel(9);

		model.initGame();

		assertThat(status.getNumLevel()).isEqualTo(1);
		verify(maze).setLevelMap(1, false);
		verify(ladybug).setLeftLifes(GameMainConstants.NBR_INIT_LIFE);
		verify(ladybug).setStatus(LadybugStatus.DEAD);
		verify(score).init();
		verify(ghosts).setNumLevel(GameMainConstants.PRESENTATION_LEVEL);
		verify(ghosts).setInitSpeedsForPresentation(GameMainConstants.PRESENTATION_LEVEL);
		verify(ghosts).setPositionToRevivorGhostPoint(maze);
		verify(ghosts).setStatus(GhostStatus.NORMAL);
		verify(ghosts).setLeftLifes(GameMainConstants.NBR_INIT_LIFE);
	}

	@Test
	@DisplayName("reprendre le niveau replace les personnages ; le fantôme d'un joueur va à la vitesse de Ladybug")
	void continuingTheLevelPlacesTheBodies() {
		var computed = Ghosts.named("Krok");
		var human = Ghosts.named("Fizz");
		human.setComputed(false);
		when(ghosts.getGhosts()).thenReturn(List.<Ghost>of(computed, human));
		when(ladybug.getSpeedIndex()).thenReturn(4);
		when(maze.getInitLadybugPos()).thenReturn(new Position(48, 96));
		status.setNumLevel(3);

		model.continueLevel();

		verify(ladybug).settingsForNewLevel(3, new Position(48, 96));
		verify(ghosts).setStartLevel(3, maze);
		assertThat(human.getSpeedIndex()).isEqualTo(4);
		assertThat(computed.getSpeedIndex()).isZero();
	}

	@Test
	@DisplayName("en jeu, chaque événement demande son son")
	void everyEventOfAGameRequestsItsSound() {
		status.setInGame();
		when(ghosts.hasScaredOrFlashedGhost()).thenReturn(true);
		when(ghosts.hasRegeneratedGhost()).thenReturn(true);
		when(ghosts.hasDyingGhost()).thenReturn(true);
		when(ghosts.getNbrEatenGhosts()).thenReturn(1);
		when(ghosts.hasTeleportedGhosts()).thenReturn(true);
		when(ladybug.isEatenAPoint()).thenReturn(true);
		when(ladybug.isNewLife()).thenReturn(true);
		when(ladybug.hasEatenAFruit()).thenReturn(true);
		when(ladybug.getStatus()).thenReturn(LadybugStatus.NORMAL);
		when(maze.getPercentageEatenPoint()).thenReturn(70);

		model.setSoundRequests();

		assertThat(newSounds.getSounds()).containsExactlyInAnyOrder(Sounds.GHOST_SCARED, Sounds.GHOST_REGENERATE,
		        Sounds.GHOST_EATEN, Sounds.LADYBUG_EAT_GHOST, Sounds.LADYBUG_CHOMP, Sounds.LADYBUG_EXTRA_PAC,
		        Sounds.COMMON_TELEPORT, Sounds.SKY_BLUE_STREET_3, Sounds.LADYBUG_EAT_FRUIT);
	}

	@Test
	@DisplayName("hors partie, les mêmes événements restent muets")
	void outsideAGameTheEventsAreSilent() {
		status.setProgramPresentation();
		when(ghosts.hasScaredOrFlashedGhost()).thenReturn(true);
		when(ghosts.hasRegeneratedGhost()).thenReturn(true);
		when(ghosts.hasDyingGhost()).thenReturn(true);
		when(ghosts.getNbrEatenGhosts()).thenReturn(1);
		when(ghosts.hasTeleportedGhosts()).thenReturn(true);
		when(ladybug.isEatenAPoint()).thenReturn(true);
		when(ladybug.isNewLife()).thenReturn(true);
		when(ladybug.hasEatenAFruit()).thenReturn(true);
		when(ladybug.getStatus()).thenReturn(LadybugStatus.NORMAL);

		model.setSoundRequests();

		assertThat(newSounds.getSounds()).isEmpty();
	}

	@Test
	@DisplayName("en jeu sans événement, seule la musique du niveau est demandée")
	void aQuietGameOnlyPlaysTheLevelMusic() {
		status.setInGame();
		when(ladybug.getStatus()).thenReturn(LadybugStatus.NORMAL);

		model.setSoundRequests();

		assertThat(newSounds.getSounds()).containsExactly(Sounds.SKY_BLUE_STREET_1);
	}

	@Test
	// À confirmer : dans AbstratGameModel.setSoundRequests, « A || B && enJeu » se lit « A || (B && enJeu) » ;
	// l'intention est sans doute « (A || B) && enJeu ». Si le code est corrigé, ce test change avec lui.
	@DisplayName("comportement actuel, à confirmer : la téléportation de Ladybug s'entend même hors partie")
	void ladybugTeleportIsHeardEvenOutsideAGame() {
		status.setProgramPresentation();
		when(ladybug.isToBeTeleported()).thenReturn(true);

		model.setSoundRequests();

		assertThat(newSounds.getSounds()).containsExactly(Sounds.COMMON_TELEPORT);
	}

	@Test
	@DisplayName("les sons du battement précédent sont oubliés")
	void thePreviousSoundsAreForgotten() {
		newSounds.addNewLife(true);

		model.setSoundRequests();

		assertThat(newSounds.getSounds()).isEmpty();
	}

	@Test
	@DisplayName("au début d'un niveau, son d'ouverture ; à la fin, l'entracte")
	void levelStartAndEndHaveTheirOwnMusic() {
		status.setLevelStarting();
		model.setSoundRequests();
		assertThat(newSounds.getSounds()).containsExactly(Sounds.GAME_BEGIN_LEVEL);

		status.setLevelEnding();
		model.setSoundRequests();
		assertThat(newSounds.getSounds()).containsExactly(Sounds.LADYBUG_INTERMISSION);
	}

	@Test
	@DisplayName("à la présentation, la musique ne joue que sur un tirage rare")
	void thePresentationMusicNeedsARareDraw() {
		status.setProgramPresentation();

		GameRandom.reseed(seedWithDraw(997));
		model.setSoundRequests();
		assertThat(newSounds.getSounds()).isEmpty();

		GameRandom.reseed(seedWithDraw(998));
		model.setSoundRequests();
		assertThat(newSounds.getSounds()).containsExactly(Sounds.MENU_MUSIC);
	}

	@Test
	@DisplayName("le son de l'agonie n'est demandé qu'à son début")
	void theDyingSoundStartsOnce() {
		status.setInGame();
		when(ladybug.getStatus()).thenReturn(LadybugStatus.DYING);

		model.setSoundRequests();
		assertThat(newSounds.getSounds()).containsExactly(Sounds.LADYBUG_IS_DYING);

		when(ladybugDying.isInProgress()).thenReturn(true);
		model.setSoundRequests();
		assertThat(newSounds.getSounds()).isEmpty();
	}
}
