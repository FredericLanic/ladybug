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
import com.kycox.game.menu.MenuCommand;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.xbox.XboxOneConstants;
import com.kycox.game.engine.controller.xboxone.Pad;
import com.kycox.game.engine.controller.xboxone.PadState;
import com.kycox.game.engine.controller.xboxone.XBoxOneControllerManager;
import com.kycox.game.engine.controller.xboxone.XboxRequest;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.input.PlayerInput;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.testutil.Snapshots;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

/**
 * Boutons de la manette → actions sur le jeu (étapes 3.5.3d et 3.5.5), avec de
 * fausses manettes : aucune manette n'a besoin d'être branchée.
 */
class XboxOneControllerTest {
	private static final Position ORIGIN = new Position(0, 0);
	private final XboxRequest ladybugPad = new XboxRequest();
	private final XboxRequest ghostPad = new XboxRequest();
	private final GameModelForController model = mock(GameModelForController.class);
	private final XBoxOneControllerManager padManager = mock(XBoxOneControllerManager.class);
	private final GameMessaging messaging = mock(GameMessaging.class);
	private final GameProperties properties = mock(GameProperties.class);
	private final LocalPreferences preferences = new LocalPreferences();
	private final Ladybug ladybug = mock(Ladybug.class);
	/** La boîte aux lettres de Ladybug (5.1) : la manette y écrit directement. */
	private final PlayerInput ladybugInput = new PlayerInput(() -> "Ladybug");
	/** La boîte aux lettres du fantôme humain (5.2) : la manette 2 y écrit directement. */
	private final PlayerInput ghostInput = new PlayerInput(() -> "Krok");
	private final GhostsGroup ghostsGroup = mock(GhostsGroup.class);
	private final PlayerInputs playerInputs = new PlayerInputs(new LadybugsGroup(java.util.List.of(ladybug)), ghostsGroup);
	private final DesktopMenu menu = mock(DesktopMenu.class);
	private final RoomControls localRoom = mock(RoomControls.class);
	private XboxOneController controller;
	/** La photo de la partie que reçoit la manette (4.6) : rien de spécial par défaut. */
	private GameSnapshot snapshot = Snapshots.inGame(Snapshots.ladybug(false, false), List.of());

	private final ConnectedPads connectedPads = new ConnectedPads();

	@BeforeEach
	void setUp() {
		when(ladybug.getName()).thenReturn(PlayerInputs.LADYBUG_NAME);
		when(ladybug.getPlayerInput()).thenReturn(ladybugInput);
		var humanGhost = mock(Ghost.class);
		when(humanGhost.getPlayerInput()).thenReturn(ghostInput);
		when(humanGhost.getName()).thenReturn("Krok"); // la table du salon trouve les fantômes par leur nom (20.4)
		when(ghostsGroup.getHumanGhosts()).thenReturn(List.of(humanGhost));
		when(padManager.isAvailable()).thenReturn(true);
		controller = new XboxOneController(new LocalControlTarget(model, playerInputs), padManager, messaging, properties, preferences,
		        playerInputs, ladybugPad, ghostPad, menu, localRoom, connectedPads);
		when(model.getLadybug()).thenReturn(ladybug);
		when(model.getUnComputedGhost()).thenReturn(Optional.empty());
		// comme au démarrage du jeu : les manettes sont lues une première fois au repos ;
		// depuis D28 (20.1), un bouton déjà enfoncé au branchement ne compte pas
		ladybugPad.readCurrentState(Pad.connected().build());
		ghostPad.readCurrentState(Pad.connected().build());
	}

	private void press(PadState ladybugState, PadState ghostState) {
		ladybugPad.readCurrentState(ladybugState);
		ghostPad.readCurrentState(ghostState);
		controller.handleRequests();
		controller.onApplicationEvent(new EventGameModel(model, snapshot)); // les vibrations
	}

	private void press(Pad ladybugState) {
		press(ladybugState.build(), PadState.disconnected());
	}

	// --- écran de présentation

	@Test
	void theCrossAndTheButtonsDriveTheMenu() {
		when(model.isProgramPresentation()).thenReturn(true);

		press(Pad.connected().dpadUp().dpadDown().dpadLeft().dpadRight().a().b());

		for (var command : MenuCommand.values()) {
			verify(menu).apply(command);
		}
		verify(properties, never()).changeLadybugSkin();
	}

	@Test
	void theViewButtonShowsTheHelpWhileHeld() {
		when(model.isProgramPresentation()).thenReturn(true);

		press(Pad.connected().back());

		assertThat(preferences.isShowHelpForXboxes()).isTrue();
	}

	// --- en partie

	@Test
	void leftStickMovesLadybugInEveryDirection() {
		when(model.isInGame()).thenReturn(true);
		press(Pad.connected().leftStick(-1f, 0));
		assertThat(ladybugInput.requested()).isEqualTo(GameMainConstants.POINT_LEFT);
		press(Pad.connected().leftStick(1f, 0));
		assertThat(ladybugInput.requested()).isEqualTo(GameMainConstants.POINT_RIGHT);
		press(Pad.connected().leftStick(0, 1f)); // convention de PadState : positif = haut
		assertThat(ladybugInput.requested()).isEqualTo(GameMainConstants.POINT_UP);
		press(Pad.connected().leftStick(0, -1f));
		assertThat(ladybugInput.requested()).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(ladybugInput.lastSource()).contains(InputSource.XBOX_PAD_1);
	}

	/** En diagonale, un seul ordre par battement : deux ordres alternés inondaient le serveur. */
	@Test
	void aStickHeldInDiagonalGivesOnlyItsMostPushedAxis() {
		var target = mock(ControlTarget.class);
		when(target.phase()).thenReturn(ControlPhase.GAME);
		var diagonalController = new XboxOneController(target, padManager, messaging, properties, preferences,
		        playerInputs, ladybugPad, ghostPad, menu, localRoom, connectedPads);
		ladybugPad.readCurrentState(Pad.connected().leftStick(0.9f, 0.6f).build());

		diagonalController.handleRequests();

		verify(target).move(InputSource.XBOX_PAD_1, GameMainConstants.POINT_RIGHT);
		verify(target, never()).move(InputSource.XBOX_PAD_1, GameMainConstants.POINT_UP);
	}

	@Test
	void theLeftStickWinsOverTheRightOne() {
		when(model.isInGame()).thenReturn(true);

		press(Pad.connected().leftStick(-1f, 0).rightStick(0, 1f));

		assertThat(ladybugInput.requested()).isEqualTo(GameMainConstants.POINT_LEFT);
	}

	@Test
	void secondPadMovesTheHumanGhost() {
		when(model.isInGame()).thenReturn(true);
		press(PadState.disconnected(), Pad.connected().rightStick(-1f, 0).build());
		assertThat(ghostInput.requested()).isEqualTo(GameMainConstants.POINT_LEFT);
		press(PadState.disconnected(), Pad.connected().leftStick(1f, 0).build());
		assertThat(ghostInput.requested()).isEqualTo(GameMainConstants.POINT_RIGHT);
		press(PadState.disconnected(), Pad.connected().leftStick(0, 1f).build());
		assertThat(ghostInput.requested()).isEqualTo(GameMainConstants.POINT_UP);
		press(PadState.disconnected(), Pad.connected().leftStick(0, -1f).build());
		assertThat(ghostInput.requested()).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(ghostInput.lastSource()).contains(InputSource.XBOX_PAD_2);
		assertThat(ladybugInput.hasRequest()).as("la manette 2 ne pilote pas Ladybug").isFalse();
	}

	@Test
	void startPausesAndBackAsksToEndTheGame() {
		when(model.isInGame()).thenReturn(true);
		press(Pad.connected().back().start());
		verify(model).setGameInPause();
		verify(model).askForceEndGame();
	}

	@Test
	void endGameQuestion() {
		// convention Xbox (20.1) : A = oui, quitter ; B = non, continuer
		when(model.isGameAskForceEndGame()).thenReturn(true);
		press(Pad.connected().b());
		verify(model).setInGame();
		press(Pad.connected().a());
		verify(model).forceStopGame();
	}

	@Test
	void vibrationsOnMegaPointAndTeleport() {
		when(model.isInGame()).thenReturn(true);
		snapshot = Snapshots.inGame(Snapshots.ladybug(true, true), List.of(Snapshots.humanGhost(true, true)));

		press(Pad.connected());

		verify(padManager).vibrate(XboxOneConstants.LADYBUG_XBOXONE_INDEX, 0f, 0.5f, 100);
		verify(padManager).vibrate(XboxOneConstants.LADYBUG_XBOXONE_INDEX, 0f, 0.5f, 50);
		verify(padManager).vibrate(XboxOneConstants.GHOST_XBOXONE_INDEX, 0f, 0.5f, 50);
		verify(padManager).vibrate(XboxOneConstants.GHOST_XBOXONE_INDEX, 0f, 0.5f, 100);
	}

	@Test
	void eachPadVibratesForItsOwnLadybug() {
		when(model.isInGame()).thenReturn(true);
		playerInputs.assign(java.util.Map.of(InputSource.XBOX_PAD_3, "Cox"));
		var first = Snapshots.ladybug(false, false);
		var third = new LadybugSnapshot("Cox", ORIGIN, ORIGIN, ORIGIN, LadybugStatus.NORMAL, 3, false, 0, true, true,
		        0);
		var base = Snapshots.inGame(first, List.of());
		snapshot = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(),
		        List.of(first, third), base.ghosts(), base.maze(), base.litLampMode(), base.levelRendering(),
		        base.scoreMessages(), base.sounds());

		press(Pad.connected());

		verify(padManager).vibrate(2, 0f, 0.5f, 100);
		verify(padManager).vibrate(2, 0f, 0.5f, 50);
	}

	// --- partout

	@Test
	void dpadChangesSoundAndLooks() {
		press(Pad.connected().dpadUp().dpadDown().dpadLeft().dpadRight().rightStickClick());
		assertThat(preferences.isSoundActive()).isFalse();
		verify(messaging).addSoundMode(false);
		verify(properties).changeLadybugSkin();
		verify(properties).changeGhostHeadBand();
		verify(properties).changeGhostHat();
		verify(messaging).addIamLadybug();
	}

	@Test
	void ghostPadRightStickClickSaysIAmTheGhost() {
		press(PadState.disconnected(), Pad.connected().rightStickClick().build());
		verify(messaging).addIamGhost();
	}

	/**
	 * D28 (20.1) : un bouton tenu d'un écran à l'autre n'agit qu'une fois. Avec la
	 * convention Xbox, A sert à « valider » puis à « oui, quitter » : A tenu
	 * depuis le menu ne doit pas confirmer la sortie demandée plus tard.
	 */
	@Test
	void aButtonHeldFromOneScreenToTheNextDoesNotActAgain() {
		var aHeld = Pad.connected().a();
		when(model.isProgramPresentation()).thenReturn(true);
		press(aHeld);
		verify(menu).apply(MenuCommand.CONFIRM);

		// écrans de transition, puis en jeu : A toujours tenu
		when(model.isProgramPresentation()).thenReturn(false);
		press(aHeld);
		when(model.isInGame()).thenReturn(true);
		press(aHeld);
		press(Pad.connected().a().back()); // Back : « quitter la partie ? »
		verify(model).askForceEndGame();

		when(model.isInGame()).thenReturn(false);
		when(model.isGameAskForceEndGame()).thenReturn(true);
		press(aHeld);
		verify(model, never()).forceStopGame();

		press(Pad.connected()); // A relâché…
		press(aHeld); // … puis appuyé : là, oui
		verify(model).forceStopGame();
	}

	/**
	 * La salle avec une manette : la croix ou le stick gauche choisissent, A fait
	 * entrer, ≡ valide, B retire, ⧉ revient au menu.
	 */
	@Test
	void theRoomWithAPad() {
		when(model.isProgramLobby()).thenReturn(true);
		var rest = Pad.connected().build();

		press(Pad.connected().dpadUp().dpadRight().start().b().build(), rest);
		for (var command : List.of(MenuCommand.UP, MenuCommand.RIGHT, MenuCommand.CONFIRM, MenuCommand.BACK)) {
			verify(localRoom).apply(InputSource.XBOX_PAD_1, command);
		}
		press(rest, Pad.connected().a().build());
		verify(localRoom).join(InputSource.XBOX_PAD_2);
		press(rest, Pad.connected().back().build());
		verify(model).leaveLobby();
		verify(messaging, never()).addSoundMode(org.mockito.ArgumentMatchers.anyBoolean());
	}

	@Test
	void aPadThatEntersTheRoomVibrates() {
		when(model.isProgramLobby()).thenReturn(true);
		when(localRoom.contains(InputSource.XBOX_PAD_1)).thenReturn(false, true);

		press(Pad.connected().a().build(), PadState.disconnected());

		verify(padManager).vibrate(org.mockito.ArgumentMatchers.eq(0), org.mockito.ArgumentMatchers.anyFloat(),
		        org.mockito.ArgumentMatchers.anyFloat(), org.mockito.ArgumentMatchers.anyInt());
		verify(localRoom).leave(InputSource.XBOX_PAD_2);
	}

	@Test
	void connectionMessages() {
		// manettes d'abord débranchées : ce test vérifie justement le branchement
		ladybugPad.readCurrentState(PadState.disconnected());
		ghostPad.readCurrentState(PadState.disconnected());
		press(Pad.connected().build(), Pad.connected().build());
		verify(messaging).addXboxLadybugConnected();
		verify(messaging).addXboxGhostConnected();
		assertThat(preferences.isAtLeastOneXboxOneConnected()).isTrue();

		press(PadState.disconnected(), PadState.disconnected());
		verify(messaging).addXboxLadybugDisconnected();
		verify(messaging).addXboxGhostDisconnected();
	}

	@Test
	void noPadMeansNoAction() {
		when(model.isInGame()).thenReturn(true);
		press(PadState.disconnected(), PadState.disconnected());
		assertThat(preferences.isAtLeastOneXboxOneConnected()).isFalse();
		assertThat(ladybugInput.hasRequest()).isFalse();
		assertThat(ghostInput.hasRequest()).isFalse();
	}

	/**
	 * Les manettes 3 et 4 sont lues comme les deux premières et peuvent entrer dans
	 * la salle. Le test passe par la lecture du matériel
	 * ({@code poll}), seul chemin vers les manettes 3 et 4.
	 */
	@Test
	void theThirdPadEntersTheRoom() {
		when(model.isProgramLobby()).thenReturn(true);
		var rest = Pad.connected().build();

		readPads(rest, rest); // branchement : un bouton déjà enfoncé ne compterait pas (D28)
		readPads(rest, Pad.connected().a().build());

		verify(localRoom).join(InputSource.XBOX_PAD_3);
	}

	/** Un battement complet : Jamepad (simulé) donne l'état des manettes 1 et 3 ; 2 et 4 sont débranchées. */
	private void readPads(PadState pad1, PadState pad3) {
		when(padManager.state(0)).thenReturn(pad1);
		when(padManager.state(1)).thenReturn(PadState.disconnected());
		when(padManager.state(2)).thenReturn(pad3);
		when(padManager.state(3)).thenReturn(PadState.disconnected());
		controller.poll();
	}

	@Test
	void unavailablePadsAreNeitherReadNorMadeToVibrate() {
		when(padManager.isAvailable()).thenReturn(false);
		when(model.isInGame()).thenReturn(true);
		snapshot = Snapshots.inGame(Snapshots.ladybug(true, true), List.of());

		controller.poll();
		controller.onApplicationEvent(new EventGameModel(model, snapshot));

		verify(padManager, never()).update();
		verify(padManager, never()).vibrate(anyInt(), anyFloat(), anyFloat(), anyInt());
	}

	@Test
	void pollingReadsTheHardwareOnce() {
		var rest = Pad.connected().build();

		readPads(rest, rest);

		verify(padManager).update();
	}

	@Test
	void outsideTheGameTheSnapshotMakesNothingVibrate() {
		when(model.isProgramPresentation()).thenReturn(true);
		snapshot = Snapshots.inGame(Snapshots.ladybug(true, true), List.of());

		controller.onApplicationEvent(new EventGameModel(model, snapshot));

		verify(padManager, never()).vibrate(anyInt(), anyFloat(), anyFloat(), anyInt());
	}

	// --- manette perdue en partie (C57, 20.5.3a)

	@Test
	void aLostPadThatDrivesACharacterPausesTheGame() {
		playerInputs.assign(java.util.Map.of(InputSource.XBOX_PAD_1, PlayerInputs.LADYBUG_NAME, InputSource.XBOX_PAD_2,
		        "Krok"));
		when(model.isInGame()).thenReturn(true);
		press(PadState.disconnected(), Pad.connected().build()); // la manette 1 pilote Ladybug
		verify(model).pauseGame();
		verify(messaging).addPadLost(1, PlayerInputs.LADYBUG_NAME);

		press(Pad.connected().build(), Pad.connected().build()); // rebranchée
		press(Pad.connected().build(), PadState.disconnected()); // la manette 2 (Krok) part
		verify(messaging).addPadLost(2, "Krok");
	}

	@Test
	void aLostPadWhoseCharacterHasAnotherDeviceDoesNotPause() {
		when(model.isInGame()).thenReturn(true);
		press(PadState.disconnected(), Pad.connected().build()); // par défaut : les flèches pilotent aussi Ladybug
		verify(model, never()).pauseGame();
	}

	@Test
	void aFreePadTakesTheCharacterWhoWaits() {
		playerInputs.assign(java.util.Map.of(InputSource.XBOX_PAD_1, PlayerInputs.LADYBUG_NAME));
		when(model.isInGame()).thenReturn(true);
		press(PadState.disconnected(), Pad.connected().build());
		verify(model).pauseGame();
		verify(model, never()).resumeGame();

		press(PadState.disconnected(), Pad.connected().a().build()); // la manette 2, libre, appuie
		verify(model).resumeGame();
		assertThat(playerInputs.characterOf(InputSource.XBOX_PAD_2)).contains(PlayerInputs.LADYBUG_NAME);
	}

	@Test
	void theSamePadComingBackResumesTheGame() {
		playerInputs.assign(java.util.Map.of(InputSource.XBOX_PAD_1, PlayerInputs.LADYBUG_NAME));
		when(model.isInGame()).thenReturn(true);
		press(PadState.disconnected(), PadState.disconnected());
		press(Pad.connected().build(), PadState.disconnected()); // rebranchée, au repos
		verify(model, never()).resumeGame();
		press(Pad.connected().b().build(), PadState.disconnected());
		verify(model).resumeGame();
		assertThat(playerInputs.characterOf(InputSource.XBOX_PAD_1)).contains(PlayerInputs.LADYBUG_NAME);
	}

	@Test
	void aLostPadOutsideTheGameDoesNotPause() {
		when(model.isInGame()).thenReturn(false);
		press(PadState.disconnected(), Pad.connected().build());
		verify(model, never()).pauseGame();
	}

	@Test
	void aPadThatDrivesNobodyDoesNotPauseTheGame() {
		when(model.isInGame()).thenReturn(true);
		press(Pad.connected().build(), Pad.connected().build());
		press(Pad.connected().build(), Pad.connected().build());
		verify(model, never()).pauseGame();
	}

	@Test
	void theConnectedPadsAreNotedForTheRoom() {
		press(Pad.connected().build(), PadState.disconnected());

		assertThat(connectedPads.devices()).containsExactly(InputSource.XBOX_PAD_1);
	}
}
