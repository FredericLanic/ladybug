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
package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.body.ladybug.LadybugDying;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.strategy.GameModelManageAction;
import com.kycox.game.engine.model.strategy.IGameModelAction;
import com.kycox.game.engine.model.strategy.ManageActionContext;
import com.kycox.game.engine.score.GroupMessages;
import com.kycox.game.engine.score.Score;
import com.kycox.game.engine.sound.NewSounds;
import com.kycox.game.engine.sound.SoundDurations;
import com.kycox.game.input.InputSource;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.repo.LevelRepository;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.maths.SpeedFunction;
import com.kycox.game.tools.timer.SuperPowerTimer;
import com.kycox.game.tools.timer.TickScheduler;

/** Les commandes du modèle du jeu : pause, salon, joueurs, nouvelle partie, arrêt. */
class GameModelTest {
	private final LevelRepository repository = mock(LevelRepository.class);
	private LadybugsGroup group;
	private final CurrentProgramStatus status = new CurrentProgramStatus(repository);
	private final GameMessaging messaging = mock(GameMessaging.class);
	private final GameModelManageAction manageAction = mock(GameModelManageAction.class);
	private final ManageActionContext context = mock(ManageActionContext.class);
	private final Score score = mock(Score.class);
	private final Ladybug ladybug = new Ladybug();
	private final LadybugDying ladybugDying = mock(LadybugDying.class);
	private final NewSounds newSounds = new NewSounds();
	private final LevelState levelState = mock(LevelState.class);
	private final SoundDurations durations = mock(SoundDurations.class);
	private final Ghost krok = Ghosts.named("Krok");
	private final Ghost fizz = Ghosts.named("Fizz");
	private final GhostsGroup ghosts = new GhostsGroup();
	private PlayerInputs playerInputs;
	private Lobby lobby;
	private GameModel model;

	@BeforeEach
	void setUp() {
		krok.setColor(GhostColor.RED);
		fizz.setColor(GhostColor.PINK);
		ghosts.setGhosts(List.of(krok, fizz));
		playerInputs = new PlayerInputs(ladybug, ghosts);
		lobby = new Lobby(ghosts);
		group = new LadybugsGroup(List.of(ladybug, new Ladybug()));
		group.setActiveCount(1);
		model = new GameModel(status, messaging, manageAction, score, ghosts, mock(GroupMessages.class), ladybug,
		        group, ladybugDying, newSounds, mock(Maze.class), levelState, context, mock(SnapshotPublisher.class),
		        mock(TickScheduler.class), mock(SuperPowerTimer.class), durations, lobby, playerInputs);
	}

	@Test
	@DisplayName("au démarrage (méthode init, appelée par Spring) les attentes suivent la durée des sons")
	void initSetsTheDelaysFromTheSoundDurations() throws ReflectiveOperationException {
		var noAction = mock(IGameModelAction.class);
		when(context.getNoAction()).thenReturn(noAction);
		when(durations.of(Sounds.LADYBUG_IS_DYING)).thenReturn(11L);
		when(durations.of(Sounds.GAME_BEGIN_LEVEL)).thenReturn(22L);
		when(durations.of(Sounds.LADYBUG_INTERMISSION)).thenReturn(33L);
		Method init = GameModel.class.getDeclaredMethod("init");
		init.setAccessible(true);

		init.invoke(model);

		assertThat(status.getGameStatus()).isEqualTo(GameStatus.PROGRAM_START);
		verify(manageAction).changeStrategy(noAction);
		verify(ladybugDying).setAgonyDuration(11L);
		verify(context).setBeginningDuration(22L);
		verify(context).setTimeEndingMilliseconds(1500L);
		verify(context).setEndingLevelMilliseconds(33L);
	}

	/** La photo d'un modèle qui joue avec ce groupe. */
	private GameSnapshot snapshotOf(LadybugsGroup group) {
		var messages = mock(GroupMessages.class);
		return GameSnapshotFactory.of(new GameModel(status, messaging, manageAction, score, ghosts, messages, ladybug,
		        group, ladybugDying, newSounds, mock(Maze.class), levelState, context, mock(SnapshotPublisher.class),
		        mock(TickScheduler.class), mock(SuperPowerTimer.class), durations, lobby, playerInputs));
	}

	@Test
	@DisplayName("la photo porte tous les Ladybug du groupe, et le premier sert au bureau")
	void theSnapshotListsEveryLadybug() {
		var second = new Ladybug();
		ladybug.setPosition(new Position(0, 0));
		second.setPosition(new Position(48, 0));
		second.setColor(LadybugColor.RED);
		var group = new LadybugsGroup(List.of(ladybug, second));

		var snapshot = snapshotOf(group);

		assertThat(snapshot.ladybugs()).extracting(LadybugSnapshot::position)
		        .containsExactly(new Position(0, 0), new Position(48, 0));
		assertThat(snapshot.ladybug().position()).isEqualTo(new Position(0, 0));
		assertThat(snapshot.ladybugs()).extracting(LadybugSnapshot::color)
		        .containsExactly(LadybugColor.BLUE, LadybugColor.RED);
	}

	@Test
	@DisplayName("la photo dit quel Ladybug revient en jeu, encore protégé")
	void theSnapshotTellsWhichLadybugIsProtected() {
		var second = new Ladybug();
		second.setSpeedFunction(mock(SpeedFunction.class));
		second.setLeftLifes(2);
		second.startAgony(0);
		second.lifeBeat(1, new Position(48, 0));

		var snapshot = snapshotOf(new LadybugsGroup(List.of(ladybug, second)));

		assertThat(snapshot.ladybugs()).extracting(LadybugSnapshot::protectedFromGhosts).containsExactly(false, true);
	}

	@Test
	@DisplayName("la pause s'inverse à chaque appui et s'annonce au joueur")
	void thePauseTogglesAndIsAnnounced() {
		model.setGameInPause();

		assertThat(status.isGameInPause()).isTrue();
		verify(messaging).addGameInPause(true);

		model.setGameInPause();

		assertThat(status.isGameInPause()).isFalse();
		verify(messaging).addGameInPause(false);
	}

	@Test
	@DisplayName("tant qu'un personnage attend sa manette, la pause ne se lève pas")
	void thePauseCannotBeLiftedWhileAPadIsAwaited() {
		model.pauseGame();
		playerInputs.waitFor("Krok", InputSource.XBOX_PAD_2, 0);

		model.setGameInPause();

		assertThat(status.isGameInPause()).isTrue();
		verify(messaging, never()).addGameInPause(false);
	}

	@Test
	@DisplayName("la reprise lève la pause et l'annonce")
	void resumingLiftsThePause() {
		model.pauseGame();
		assertThat(status.isGameInPause()).isTrue();

		model.resumeGame();

		assertThat(status.isGameInPause()).isFalse();
		verify(messaging).addGameInPause(false);
	}

	@Test
	@DisplayName("au bout de 60 s sans manette, le fantôme revient à l'ordinateur et la partie reprend")
	void anExpiredGhostGoesBackToTheComputer() {
		krok.setComputed(false);
		status.setInGame();
		model.pauseGame();
		playerInputs.waitFor("Krok", InputSource.XBOX_PAD_2, System.currentTimeMillis() - 61_000);

		model.beat();

		assertThat(krok.isComputed()).isTrue();
		assertThat(status.isGameInPause()).isFalse();
		assertThat(playerInputs.waiting()).isEmpty();
	}

	@Test
	@DisplayName("avant 60 s, le fantôme attend toujours son joueur")
	void aRecentlyLostGhostStillWaits() {
		krok.setComputed(false);
		status.setInGame();
		model.pauseGame();
		playerInputs.waitFor("Krok", InputSource.XBOX_PAD_2, System.currentTimeMillis() - 30_000);

		model.beat();

		assertThat(krok.isComputed()).isFalse();
		assertThat(status.isGameInPause()).isTrue();
		assertThat(playerInputs.waiting()).isPresent();
	}

	@Test
	@DisplayName("hors partie, plus personne n'attend de manette")
	void nobodyWaitsOutsideAGame() {
		krok.setComputed(false);
		status.setProgramPresentation();
		playerInputs.waitFor("Krok", InputSource.XBOX_PAD_2, 0);

		model.beat();

		assertThat(playerInputs.waiting()).isEmpty();
		assertThat(krok.isComputed()).isFalse();
	}

	@Test
	@DisplayName("un battement repart d'une liste de sons vide")
	void aBeatForgetsThePreviousSounds() {
		newSounds.addNewLife(true);

		model.beat();

		assertThat(newSounds.getSounds()).isEmpty();
	}

	@Test
	@DisplayName("l'arrêt forcé efface l'ancien score, termine la partie et coupe les sons")
	void forcingTheStopEndsTheGame() {
		newSounds.addNewLife(true);

		model.forceStopGame();

		verify(score).setOldScore(-1);
		assertThat(status.getGameStatus()).isEqualTo(GameStatus.GAME_END);
		assertThat(newSounds.getSounds()).isEmpty();
	}

	@Test
	@DisplayName("un seul joueur : tous les fantômes sont à l'ordinateur")
	void singlePlayerGivesEveryGhostToTheComputer() {
		krok.setComputed(false);

		model.setMultiPlayers(false);

		assertThat(ghosts.getHumanGhosts()).isEmpty();
		assertThat(model.getNbrPlayers()).isEqualTo(1);
		assertThat(model.getUnComputedGhost()).isEmpty();
		verify(messaging).addPlayerMode(false);
	}

	@Test
	@DisplayName("deux joueurs : un seul fantôme est confié au deuxième")
	void twoPlayersGiveOneGhostToAHuman() {
		model.setMultiPlayers(true);

		assertThat(ghosts.getHumanGhosts()).hasSize(1);
		assertThat(model.getNbrPlayers()).isEqualTo(2);
		assertThat(model.getUnComputedGhost()).contains(ghosts.getHumanGhosts().get(0));
		verify(messaging).addPlayerMode(true);
	}

	@Test
	@DisplayName("ouvrir le salon replace le curseur en haut, le quitter ramène à la présentation")
	void theLobbyOpensAndCloses() {
		lobby.apply(new LobbyCommand.MoveRow(1));

		model.openLobby();

		assertThat(lobby.activeRow()).isZero();
		assertThat(model.isProgramLobby()).isTrue();

		model.leaveLobby();

		assertThat(model.isProgramLobby()).isFalse();
		assertThat(model.isProgramPresentation()).isTrue();
	}

	@Test
	@DisplayName("lancer depuis le salon : le fantôme choisi devient humain et suit ses commandes")
	void startingFromTheLobbyAppliesTheChoices() {
		fizz.setComputed(false);
		lobby.apply(new LobbyCommand.MoveRow(1));
		lobby.apply(new LobbyCommand.ChangeCharacter(1));

		model.startFromLobby();

		assertThat(ghosts.getHumanGhosts()).containsExactly(krok);
		assertThat(playerInputs.characterOf(InputSource.KEYBOARD_ZQSD)).contains("Krok");
		assertThat(playerInputs.characterOf(InputSource.XBOX_PAD_1)).isEmpty();
		assertThat(model.isProgramAskKeepPreviousGameLevel()).isTrue();
	}

	@Test
	@DisplayName("un salon pas prêt ne lance rien")
	void anUnreadyLobbyStartsNothing() {
		status.setProgramLobby();
		krok.setComputed(false);
		lobby.setConnectedPads(Set.of(InputSource.XBOX_PAD_1));
		lobby.apply(new LobbyCommand.MoveRow(1));
		lobby.apply(new LobbyCommand.ChangeCharacter(1));
		lobby.apply(new LobbyCommand.ChangeControls(1));
		lobby.apply(new LobbyCommand.ChangeControls(1));
		lobby.setConnectedPads(Set.of()); // la manette choisie se débranche
		assertThat(lobby.isReady()).isFalse();

		model.startFromLobby();

		assertThat(model.isProgramLobby()).isTrue();
		assertThat(krok.isComputed()).isFalse();
	}

	@Test
	@DisplayName("une nouvelle partie au niveau 1 efface le niveau sauvegardé")
	void startingOverResetsTheStoredLevel() {
		status.setNumLevel(7);

		model.initializeLevelNumAndStartGame(true);

		verify(repository).saveNumLevel(0);
		assertThat(status.isGameStart()).isTrue();
	}

	@Test
	@DisplayName("reprendre l'ancien niveau relit le niveau sauvegardé sans l'effacer")
	void keepingTheLevelReadsTheStoredOne() {
		when(repository.getNumLevel()).thenReturn(5);

		model.initializeLevelNumAndStartGame(false);

		assertThat(status.getNumLevel()).isEqualTo(5);
		verify(repository, never()).saveNumLevel(0);
		assertThat(status.isGameStart()).isTrue();
	}

	@Test
	@DisplayName("le modèle relaie les changements de statut et les questions des contrôleurs")
	void theStatusQuestionsFollowTheStatus() {
		model.setInGame();
		assertThat(model.isInGame()).isTrue();
		assertThat(model.isGameAskForceEndGame()).isFalse();
		assertThat(model.isProgramPresentation()).isFalse();
		assertThat(model.isProgramAskKeepPreviousGameLevel()).isFalse();
		assertThat(model.isProgramLobby()).isFalse();

		model.askForceEndGame();
		assertThat(model.isGameAskForceEndGame()).isTrue();
		assertThat(model.isInGame()).isFalse();
	}

	@Test
	@DisplayName("le mode lampe et le camouflage des fantômes basculent")
	void litLampAndCamouflageToggle() {
		model.changeLitLampMode();
		verify(levelState).toggleLitLampMode();

		model.manageGhostCamouflage();
		assertThat(krok.isCamouflage()).isTrue();

		model.manageGhostCamouflage();
		assertThat(krok.isCamouflage()).isFalse();
	}

	@Test
	@DisplayName("des joueurs connectés démarrent au niveau 1, avec leurs fantômes (W2a)")
	void connectedPlayersStartAtLevelOneWithTheirGhosts() {
		status.updateNextLevel();
		fizz.setComputed(false); // reste d'une partie précédente

		model.startWithHumanGhosts(List.of("Krok"));

		assertThat(ghosts.getHumanGhosts()).containsExactly(krok);
		// sans l'attente du bureau : le niveau se charge au battement qui vient
		assertThat(status.getGameStatus()).isEqualTo(GameStatus.LEVEL_START);
		verify(repository).saveNumLevel(0);
	}

	@Test
	void settingsBeyondTheLastLevelAreRefused() {
		when(levelState.lastLevel()).thenReturn(30);

		assertThat(model.chooseSettings(true, 31, false)).isFalse();
		verify(levelState, never()).chooseLampRule(LampRule.ALWAYS);
		assertThat(model.chooseSettings(true, 30, false)).isTrue();
		verify(levelState).chooseLampRule(LampRule.ALWAYS);
		model.chooseSettings(false, 1, false);
		verify(levelState).chooseLampRule(LampRule.NEVER);
		model.chooseSettings(true, 1, true);
		verify(levelState).chooseLampRule(LampRule.DRAWN_FROM_LEVEL_4);
	}

	@Test
	@DisplayName("le nombre de Ladybug se règle à l'écran de présentation, de 1 au nombre de Ladybug connus")
	void ladybugCountIsChosenBeforeTheGame() {
		assertThat(model.chooseLadybugCount(2)).isFalse();

		status.setProgramPresentation();

		assertThat(model.chooseLadybugCount(0)).isFalse();
		assertThat(model.chooseLadybugCount(3)).isFalse();
		assertThat(group.getLadybugs()).hasSize(1);
		assertThat(model.chooseLadybugCount(2)).isTrue();
		assertThat(group.getLadybugs()).hasSize(2);
		// le Ladybug qui entre en jeu a ses vies et attend le départ, comme les autres
		assertThat(group.getLadybugs().get(1).getLeftLifes()).isEqualTo(GameMainConstants.NBR_INIT_LIFE);
		assertThat(group.getLadybugs().get(1).getStatus()).isEqualTo(LadybugStatus.DEAD);
	}

	@Test
	@DisplayName("à plusieurs, la couleur se choisit à l'écran de présentation ; en solo, le Ladybug reste bleu")
	void ladybugColorIsChosenBeforeTheGame() {
		assertThat(model.chooseLadybugColor(0, LadybugColor.RED)).isFalse();

		status.setProgramPresentation();

		assertThat(model.chooseLadybugColor(0, LadybugColor.RED)).as("en solo, toujours bleu").isFalse();
		assertThat(ladybug.getColor()).isEqualTo(LadybugColor.BLUE);

		model.chooseLadybugCount(2);

		assertThat(model.chooseLadybugColor(2, LadybugColor.RED)).isFalse();
		assertThat(model.chooseLadybugColor(0, LadybugColor.RED)).isTrue();
		assertThat(ladybug.getColor()).isEqualTo(LadybugColor.RED);

		model.chooseLadybugCount(1);

		assertThat(ladybug.getColor()).as("retour en solo : bleu").isEqualTo(LadybugColor.BLUE);
	}
}
