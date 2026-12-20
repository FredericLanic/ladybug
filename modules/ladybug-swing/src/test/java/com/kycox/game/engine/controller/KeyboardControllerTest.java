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
package com.kycox.game.engine.controller;

import com.kycox.game.menu.DesktopMenu;
import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.input.InputSource;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.testutil.GameDriver;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.event.KeyEvent;
import java.nio.file.Path;
import javax.swing.JPanel;

/**
 * Chaque touche du clavier, envoyée au vrai {@link KeyboardController} sur le vrai
 * jeu sans écran (étape 3.5.3c). Seul Échap sur l'écran de présentation n'est pas
 * testé : il ferme le programme ({@code System.exit}) ; le robot le vérifie.
 */
@Tag("integration")
class KeyboardControllerTest {
	private static final JPanel SOURCE = new JPanel();

	@TempDir
	Path saveDirectory;

	private GameDriver game;
	private KeyboardController keyboard;

	@BeforeEach
	void startGame() {
		game = GameDriver.start(42, saveDirectory);
		keyboard = new KeyboardController(game.keys(), game.bean(GameProperties.class),
		        game.bean(LocalPreferences.class), game.bean(GameMessaging.class), game.inputs(),
		        new DesktopMenu(new GameMenuActions(game.model()), game.model().getLevelState().lastLevel()));
		game.beatsUntil(GameStatus.PROGRAM_PRESENTATION, 200);
		game.beat();
	}

	/** Réglages de ce poste : depuis 4.5, hors du modèle. */
	private LocalPreferences preferences() {
		return game.bean(LocalPreferences.class);
	}

	@AfterEach
	void closeGame() {
		game.close();
	}

	private void press(int keyCode) {
		keyboard.keyPressed(new KeyEvent(SOURCE, KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
	}

	private void release(int keyCode) {
		keyboard.keyReleased(new KeyEvent(SOURCE, KeyEvent.KEY_RELEASED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
	}

	/** « Solo » est choisi à l'ouverture du menu. */
	private void chooseSolo() {
		press(KeyEvent.VK_SPACE);
	}

	/** « Multijoueur sur ce poste » : la deuxième entrée du menu. */
	private void chooseLocalMultiplayer() {
		press(KeyEvent.VK_DOWN);
		press(KeyEvent.VK_SPACE);
	}

	/** Solo puis N, comme un joueur : niveau 1, en jeu. */
	private void startLevelOne() {
		chooseSolo();
		game.beatsUntil(GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL, 10);
		press(KeyEvent.VK_N);
		game.beatsUntil(GameStatus.IN_GAME, 500);
	}

	/** Prototype FPS : F8 passe à la vue à la première personne, et seulement en pleine partie. */
	@Test
	void f8TogglesTheFirstPersonViewInGameOnly() {
		press(KeyEvent.VK_F8);
		assertThat(preferences().isFpsView()).isFalse(); // pas en partie : sans effet

		startLevelOne();
		press(KeyEvent.VK_F8);
		assertThat(preferences().isFpsView()).isTrue();
		press(KeyEvent.VK_F8);
		assertThat(preferences().isFpsView()).isFalse();
	}

	/** Prototype FPS : les flèches sont relatives au regard (haut avance, côtés tournent, bas fait demi-tour). */
	@Test
	void arrowsAreRelativeToTheHeadingInFirstPersonView() {
		var heading = GameMainConstants.POINT_UP;

		assertThat(KeyboardController.relativeTo(heading, GameMainConstants.POINT_UP)).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(KeyboardController.relativeTo(heading, GameMainConstants.POINT_LEFT)).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(KeyboardController.relativeTo(heading, GameMainConstants.POINT_RIGHT)).isEqualTo(GameMainConstants.POINT_RIGHT);
		assertThat(KeyboardController.relativeTo(heading, GameMainConstants.POINT_DOWN)).isEqualTo(GameMainConstants.POINT_DOWN);

		// regard vers la gauche : « haut » continue vers la gauche, « gauche » descend, « droite » monte
		var west = GameMainConstants.POINT_LEFT;
		assertThat(KeyboardController.relativeTo(west, GameMainConstants.POINT_UP)).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(KeyboardController.relativeTo(west, GameMainConstants.POINT_LEFT)).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(KeyboardController.relativeTo(west, GameMainConstants.POINT_RIGHT)).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(KeyboardController.relativeTo(west, GameMainConstants.POINT_DOWN)).isEqualTo(GameMainConstants.POINT_RIGHT);
	}

	/** Les touches communes (aide, son, débug, apparences) répondent sur l'écran de présentation. */
	@Test
	void commonKeysAnswerOnThePresentationScreen() {
		press(KeyEvent.VK_F1);
		release(KeyEvent.VK_F1);
		release(KeyEvent.VK_A); // une autre touche relâchée : rien ne se passe
		press(KeyEvent.VK_F2);
		press(KeyEvent.VK_F2); // le son revient comme avant
		press(KeyEvent.VK_F3);
		press(KeyEvent.VK_F4);
		press(KeyEvent.VK_F5);
		press(KeyEvent.VK_F7);

		assertThat(game.status()).isEqualTo(GameStatus.PROGRAM_PRESENTATION);
	}

	/** En partie : pause, lampe, Échap puis N reprend, Échap puis O arrête. */
	@Test
	void inGameKeysPauseAskAndStop() {
		startLevelOne();

		press(KeyEvent.VK_P);
		press(KeyEvent.VK_PAUSE); // la pause se retire
		press(KeyEvent.VK_F6);
		press(KeyEvent.VK_ESCAPE);
		assertThat(game.keys().isGameAskForceEndGame()).isTrue();
		press(KeyEvent.VK_N);
		assertThat(game.keys().isInGame()).isTrue();

		press(KeyEvent.VK_ESCAPE);
		press(KeyEvent.VK_O);
		assertThat(game.keys().isGameAskForceEndGame()).isFalse();
		assertThat(game.keys().isInGame()).isFalse();
	}

	/** Les trois groupes de touches (flèches, ZQSD, IJKL) donnent leurs ordres sans erreur. */
	@Test
	void everyMovementKeyIsAccepted() {
		startLevelOne();

		for (int key : new int[] { KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT,
		        KeyEvent.VK_Z, KeyEvent.VK_S, KeyEvent.VK_Q, KeyEvent.VK_D, KeyEvent.VK_I, KeyEvent.VK_K,
		        KeyEvent.VK_J, KeyEvent.VK_L }) {
			press(key);
		}

		assertThat(game.keys().isInGame()).isTrue();
	}

	/** À la question « reprendre la partie précédente ? », O garde le niveau sauvegardé. */
	@Test
	void yesKeepsThePreviousLevel() {
		chooseSolo();
		game.beatsUntil(GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL, 10);
		press(KeyEvent.VK_Y);

		assertThat(game.beatsUntil(GameStatus.IN_GAME, 500)).isPositive();
	}

	@Test
	void theStartLevelChosenInTheSettingsIsPlayed() {
		int[] toSettingsLevelThreeAndBack = { KeyEvent.VK_DOWN, KeyEvent.VK_DOWN, KeyEvent.VK_SPACE, KeyEvent.VK_DOWN,
		        KeyEvent.VK_RIGHT, KeyEvent.VK_RIGHT, KeyEvent.VK_ESCAPE, KeyEvent.VK_UP, KeyEvent.VK_UP };
		for (var key : toSettingsLevelThreeAndBack) {
			press(key);
		}

		startLevelOne();

		assertThat(game.model().getCurrentProgramStatus().getNumLevel()).isEqualTo(3);
	}

	@Test
	void soloHasNoHumanGhost() {
		chooseSolo();
		assertThat(game.model().getUnComputedGhost()).isEmpty();
	}

	/** C53 (20.3) : le menu ouvre le salon, où chacun choisit son personnage. */
	@Test
	void theMenuOpensTheLobby() {
		chooseLocalMultiplayer();
		assertThat(game.status()).isEqualTo(GameStatus.PROGRAM_LOBBY);
	}

	/**
	 * Le salon au clavier (20.3) : haut / bas pour la ligne, gauche / droite pour
	 * la valeur, Espace pour passer aux commandes ; Entrée lance la partie, avec les
	 * fantômes choisis joués par des humains ; Entrée n'y bascule pas le debug.
	 */
	@Test
	void theLobbyWithTheKeyboard() {
		chooseLocalMultiplayer();
		var lobby = game.model().getLobby();
		press(KeyEvent.VK_DOWN); // ligne 2
		press(KeyEvent.VK_RIGHT); // premier fantôme, ZQSD
		press(KeyEvent.VK_RIGHT); // fantôme suivant
		var chosen = lobby.rows().get(1).character();
		press(KeyEvent.VK_SPACE); // colonne « commandes »
		press(KeyEvent.VK_RIGHT); // ZQSD -> IJKL
		assertThat(lobby.rows().get(1).device()).isEqualTo(InputSource.KEYBOARD_IJKL);

		press(KeyEvent.VK_ENTER);
		assertThat(preferences().isDebugMode()).as("Entrée ne bascule pas le debug dans le salon").isFalse();
		game.beat();
		assertThat(game.status()).isNotEqualTo(GameStatus.PROGRAM_LOBBY);
		assertThat(game.model().getGroupGhosts().getHumanGhosts()).extracting(g -> g.getName()).containsExactly(chosen);
		// 20.4 : chaque groupe de touches pilote le personnage choisi dans le salon
		assertThat(game.inputs().characterOf(InputSource.KEYBOARD_ARROWS)).contains("Ladybug");
		assertThat(game.inputs().characterOf(InputSource.KEYBOARD_IJKL)).contains(chosen);
		assertThat(game.inputs().characterOf(InputSource.KEYBOARD_ZQSD)).isEmpty();
	}

	/** 20.4 : Cox en ZQSD dans le salon ; en jeu, les flèches ne font plus rien, Q la fait aller à gauche. */
	@Test
	void ladybugFollowsTheKeysChosenInTheLobby() {
		chooseLocalMultiplayer();
		press(KeyEvent.VK_RIGHT); // Cox : flèches -> ZQSD
		press(KeyEvent.VK_ENTER);
		game.beatsUntil(GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL, 10);
		press(KeyEvent.VK_N);
		game.beatsUntil(GameStatus.IN_GAME, 500);

		press(KeyEvent.VK_LEFT);
		assertThat(game.inputs().ladybug().hasRequest()).as("les flèches ne pilotent plus Cox").isFalse();
		var start = game.model().getLadybug().getPositionBlock();
		press(KeyEvent.VK_Q);
		game.beats(30);
		assertThat(game.model().getLadybug().getPositionBlock().x()).isLessThan(start.x());
		assertThat(game.inputs().ladybug().lastSource()).contains(InputSource.KEYBOARD_ZQSD);
	}

	/** Les boutons du salon (20.3 ter) : au-dessus de Cox, « jouer », que valide Espace. */
	@Test
	void thePlayButtonStartsTheGame() {
		chooseLocalMultiplayer();
		press(KeyEvent.VK_UP); // au-dessus de Cox : la ligne des boutons, sur « jouer »
		press(KeyEvent.VK_SPACE);
		game.beat();
		assertThat(game.status()).isNotEqualTo(GameStatus.PROGRAM_LOBBY);
	}

	@Test
	void theBackButtonLeavesTheLobby() {
		chooseLocalMultiplayer();
		press(KeyEvent.VK_UP);
		press(KeyEvent.VK_RIGHT); // « retour »
		press(KeyEvent.VK_SPACE);
		game.beat();
		assertThat(game.status()).isNotEqualTo(GameStatus.PROGRAM_LOBBY);
	}

	@Test
	void enterDoesNothingUntilTheLobbyIsReady() {
		chooseLocalMultiplayer();
		// une ligne de fantôme attend sa manette (« appuie sur A ») : le salon n'est pas prêt
		game.model().getLobby().setConnectedPads(java.util.Set.of(InputSource.XBOX_PAD_2));
		press(KeyEvent.VK_DOWN); // ligne 2
		press(KeyEvent.VK_RIGHT); // un fantôme, ZQSD
		press(KeyEvent.VK_SPACE); // colonne « commandes »
		press(KeyEvent.VK_LEFT); // ZQSD -> (flèches de Cox) -> « appuie sur A »
		assertThat(game.model().getLobby().rows().get(1).waitingForPad()).isTrue();
		press(KeyEvent.VK_ENTER);
		game.beat();
		assertThat(game.status()).isEqualTo(GameStatus.PROGRAM_LOBBY);
	}

	@Test
	void escapeLeavesTheLobby() {
		chooseLocalMultiplayer();
		press(KeyEvent.VK_ESCAPE);
		assertThat(game.status()).isEqualTo(GameStatus.PROGRAM_PRESENTATION);
	}

	@Test
	void sThenNStartsLevelOne() {
		startLevelOne();
		assertThat(game.model().getCurrentProgramStatus().getNumLevel()).isEqualTo(1);
	}

	@Test
	void arrowsMoveLadybug() {
		startLevelOne();
		var start = game.model().getLadybug().getPositionBlock();
		press(KeyEvent.VK_LEFT);
		game.beats(30);
		assertThat(game.model().getLadybug().getPositionBlock().x()).isLessThan(start.x());
		assertThat(game.inputs().ladybug().lastSource()).contains(InputSource.KEYBOARD_ARROWS);
	}

	@Test
	void pOrPauseFreezesThenResumesTheGame() {
		startLevelOne();
		press(KeyEvent.VK_LEFT);
		game.beats(5);

		press(KeyEvent.VK_P);
		assertThat(game.model().getCurrentProgramStatus().isGameInPause()).isTrue();
		var frozen = game.model().getLadybug().getPosition();
		game.beats(50);
		assertThat(game.model().getLadybug().getPosition()).isEqualTo(frozen);

		press(KeyEvent.VK_PAUSE); // l'autre touche, même effet
		assertThat(game.model().getCurrentProgramStatus().isGameInPause()).isFalse();
		game.beats(20);
		assertThat(game.model().getLadybug().getPosition()).isNotEqualTo(frozen);
	}

	@Test
	void escapeThenNGoesBackToTheGame() {
		startLevelOne();
		press(KeyEvent.VK_ESCAPE);
		game.beat();
		assertThat(game.status()).isEqualTo(GameStatus.ASK_FORCE_END_GAME);
		press(KeyEvent.VK_N);
		game.beat();
		assertThat(game.status()).isEqualTo(GameStatus.IN_GAME);
	}

	@Test
	void escapeThenOEndsTheGame() {
		startLevelOne();
		press(KeyEvent.VK_ESCAPE);
		game.beat();
		press(KeyEvent.VK_O);
		game.beatsUntil(GameStatus.PROGRAM_PRESENTATION, 200);
		assertThat(game.status()).isEqualTo(GameStatus.PROGRAM_PRESENTATION);
	}

	@Test
	void f1ShowsTheHelpWhileHeldDown() {
		press(KeyEvent.VK_F1);
		assertThat(preferences().isShowHelpForKeys()).isTrue();
		release(KeyEvent.VK_F1);
		assertThat(preferences().isShowHelpForKeys()).isFalse();
	}

	@Test
	void f2SwitchesTheSound() {
		var before = preferences().isSoundActive();
		press(KeyEvent.VK_F2);
		assertThat(preferences().isSoundActive()).isNotEqualTo(before);
	}

	@Test
	void f3ToF5ChangeTheLooks() {
		var properties = game.bean(GameProperties.class);
		var skin = properties.hasLadybugSkin();
		var headband = properties.hasGhostHeadBand();
		var hat = properties.hasGhostHat();

		press(KeyEvent.VK_F3);
		press(KeyEvent.VK_F4);
		press(KeyEvent.VK_F5);

		assertThat(properties.hasLadybugSkin()).isNotEqualTo(skin);
		assertThat(properties.hasGhostHeadBand()).isNotEqualTo(headband);
		assertThat(properties.hasGhostHat()).isNotEqualTo(hat);
	}

	@Test
	void f6SwitchesTheLampModeInGame() {
		startLevelOne();
		var before = game.model().getLevelState().isLitLampMode();
		press(KeyEvent.VK_F6);
		assertThat(game.model().getLevelState().isLitLampMode()).isNotEqualTo(before);
	}

	@Test
	void f7CamouflagesTheGhosts() {
		var ghost = game.model().getGroupGhosts().getGhosts().get(0);
		var before = ghost.isCamouflage();
		press(KeyEvent.VK_F7);
		assertThat(ghost.isCamouflage()).isNotEqualTo(before);
	}

	@Test
	void enterSwitchesTheDebugModeInGame() {
		startLevelOne();
		var before = preferences().isDebugMode();
		press(KeyEvent.VK_ENTER);
		assertThat(preferences().isDebugMode()).isNotEqualTo(before);
	}

	@Test
	void aFreeKeyGroupTakesTheCharacterWaitingForItsPad() {
		startLevelOne();
		game.inputs().assign(java.util.Map.of(InputSource.XBOX_PAD_1, "Ladybug"));
		game.inputs().waitFor("Ladybug", InputSource.XBOX_PAD_1, 0); // C57 : sa manette est perdue
		press(KeyEvent.VK_UP); // les flèches sont libres : elles reprennent Ladybug
		assertThat(game.inputs().waiting()).isEmpty();
		assertThat(game.inputs().characterOf(InputSource.KEYBOARD_ARROWS)).contains("Ladybug");
	}
}
