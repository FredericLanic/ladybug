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

import com.kycox.game.engine.controller.xboxone.XBoxOneControllerManager;
import com.kycox.game.engine.controller.xboxone.XboxRequest;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.GameModelForController;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.GameMainConstants;

import org.springframework.context.ApplicationListener;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * La manette Xbox pilote le jeu (comme le clavier, mais avec les boutons).
 *
 * <p>Étape 3.5.3d : active sur tous les systèmes (avant : Windows seulement) ; le
 * gestionnaire Jamepad est <b>utilisé</b> au lieu d'être hérité (composition, dette
 * D19). La traduction « boutons → actions » ({@link #handleRequests}) se teste
 * avec une fausse manette ({@code PadState}).
 */
@GuiComponent
public class XboxOneController implements ApplicationListener<EventGameModel> {
	/** L'appareil de chaque manette, dans l'ordre des numéros SDL. */
	private static final List<InputSource> PAD_DEVICES = List.of(InputSource.XBOX_PAD_1, InputSource.XBOX_PAD_2,
	        InputSource.XBOX_PAD_3, InputSource.XBOX_PAD_4);

	/** La croix ou le stick gauche, dans le menu comme dans la salle. */
	private static final Map<MenuCommand, Predicate<XboxRequest>> DIRECTIONS = new EnumMap<>(Map.of(
	        MenuCommand.UP, pad -> pad.isDpadUp() || pad.isLeftStickPushedUp(),
	        MenuCommand.DOWN, pad -> pad.isDpadDown() || pad.isLeftStickPushedDown(),
	        MenuCommand.LEFT, pad -> pad.isDpadLeft() || pad.isLeftStickPushedLeft(),
	        MenuCommand.RIGHT, pad -> pad.isDpadRight() || pad.isLeftStickPushedRight()));

	/** Vibration d'une manette : force du moteur droit et les deux durées. */
	private static final float PULSE_STRENGTH = 0.5f;
	private static final int LONG_PULSE_MILLIS = 100;
	private static final int SHORT_PULSE_MILLIS = 50;

	private final XBoxOneControllerManager padManager;
	private final GameMessaging gameMessaging;
	private GameModelForController gameModelForController;
	private final GameProperties gameProperties;
	private final XboxRequest xboxOneLadybug;
	private final XboxRequest xboxOneUnComputedGhost;
	/** Les quatre manettes, dans l'ordre : l'indice est le numéro SDL et celui de {@link #PAD_DEVICES} (20.5.2). */
	private final List<XboxRequest> pads;
	/** Réglages de ce poste (aide, son, manette branchée), écrits sans passer par le modèle (4.5). */
	private final LocalPreferences localPreferences;
	/** Les ordres de déplacement vont directement au joueur concerné (5.1). */
	private final PlayerInputs playerInputs;
	/** Le menu d'accueil, montré sur l'écran de présentation. */
	private final DesktopMenu menu;
	/** La salle du poste, montrée avant une partie à plusieurs. */
	private final LocalRoom localRoom;

	public XboxOneController(XBoxOneControllerManager padManager,
							 GameMessaging gameMessaging,
							 GameProperties gameProperties,
							 LocalPreferences localPreferences,
							 PlayerInputs playerInputs,
							 XboxRequest xboxOneLadybug,
							 XboxRequest xboxOneUnComputedGhost,
							 DesktopMenu menu,
							 LocalRoom localRoom) {
		this.menu = menu;
		this.localRoom = localRoom;
		this.playerInputs = playerInputs;
		this.padManager = padManager;
		this.gameMessaging = gameMessaging;
		this.gameProperties = gameProperties;
		this.localPreferences = localPreferences;
		this.xboxOneLadybug = xboxOneLadybug;
		this.xboxOneUnComputedGhost = xboxOneUnComputedGhost;
		// les manettes 3 et 4 n'ont pas de rôle fixe : elles n'existent que par la salle
		this.pads = List.of(xboxOneLadybug, xboxOneUnComputedGhost, new XboxRequest(), new XboxRequest());
	}

	/** Vrai si au moins une manette branchée satisfait ce critère (appui sur un bouton de menu). */
	private boolean anyPad(Predicate<XboxRequest> criterion) {
		return pads.stream().anyMatch(criterion);
	}

	/**
	 * Vibrations lues dans la photo de la partie (4.6), et non dans le modèle. Chaque
	 * manette vibre pour le personnage qu'elle pilote (table de la salle, 20.4).
	 */
	private void doVibrationsInGame(GameSnapshot snapshot) {
		for (var i = 0; i < PAD_DEVICES.size(); i++) {
			doVibrationsInGame(snapshot, PAD_DEVICES.get(i), i);
		}
	}

	private void doVibrationsInGame(GameSnapshot snapshot, InputSource device, int padIndex) {
		playerInputs.characterOf(device).ifPresent(character -> {
			snapshot.ladybugs().stream().filter(ladybug -> ladybug.name().equals(character)).findFirst()
			        .ifPresent(ladybug -> vibrateForLadybug(ladybug, padIndex));
			snapshot.ghosts().stream().filter(ghost -> ghost.name().equals(character) && !ghost.computed())
			        .findFirst().ifPresent(ghost -> vibrateForGhost(ghost, padIndex));
		});
	}

	private void vibrateForLadybug(LadybugSnapshot ladybug, int padIndex) {
		if (ladybug.eatenAMegaPoint()) {
			padManager.vibrate(padIndex, 0f, PULSE_STRENGTH, LONG_PULSE_MILLIS);
		}
		if (ladybug.toBeTeleported()) {
			padManager.vibrate(padIndex, 0f, PULSE_STRENGTH, SHORT_PULSE_MILLIS);
		}
	}

	private void vibrateForGhost(GhostSnapshot ghost, int padIndex) {
		if (ghost.toBeTeleported()) {
			padManager.vibrate(padIndex, 0f, PULSE_STRENGTH, SHORT_PULSE_MILLIS);
		}
		if (ghost.dying()) {
			padManager.vibrate(padIndex, 0f, PULSE_STRENGTH, LONG_PULSE_MILLIS);
		}
	}

	private boolean isOneXboxOneConnected() {
		return anyPad(XboxRequest::isConnected);
	}

	private void manageBothXboxesOneCommon() {
		if (anyPad(XboxRequest::isDpadUp)) {
			gameMessaging.addSoundMode(localPreferences.toggleSound());
		}
		if (anyPad(XboxRequest::isDpadDown)) {
			gameProperties.changeLadybugSkin();
		}
		if (anyPad(XboxRequest::isDpadRight)) {
			gameProperties.changeGhostHeadBand();
		}
		if (anyPad(XboxRequest::isDpadLeft)) {
			gameProperties.changeGhostHat();
		}
		if (xboxOneLadybug.isRightStick()) {
			gameMessaging.addIamLadybug();
		}
		if (xboxOneUnComputedGhost.isRightStick()) {
			gameMessaging.addIamGhost();
		}
	}

	/**
	 * Convention des jeux Xbox (étape 20.1, choisie par Frédéric) : A = oui,
	 * B = non ; Start = pause ; Back (« Affichage ») = « quitter la partie ? ».
	 */
	private void manageBothXboxesOneInGame() {
		if (anyPad(XboxRequest::isBackPressed)) {
			gameModelForController.askForceEndGame();
		}
		if (anyPad(XboxRequest::isStart)) {
			gameModelForController.setGameInPause();
		}
	}

	/**
	 * Le menu d'accueil : croix ou stick gauche pour se déplacer, A pour valider,
	 * B pour revenir ; ⧉ tenu montre l'aide.
	 */
	private void manageMenuWithPads() {
		DIRECTIONS.forEach((command, direction) -> applyToMenuIf(direction, command));
		applyToMenuIf(XboxRequest::isAButton, MenuCommand.CONFIRM);
		applyToMenuIf(XboxRequest::isBButton, MenuCommand.BACK);
		localPreferences.setShowHelpForXboxes(anyPad(XboxRequest::isBackButton));
	}

	private void applyToMenuIf(Predicate<XboxRequest> criterion, MenuCommand command) {
		if (anyPad(criterion)) {
			menu.apply(command);
		}
	}

	/**
	 * Règle C57 : une manette qui pilote un personnage vient d'être débranchée en
	 * partie → pause et message « manette 2 deconnectee : blub attend ».
	 */
	private void pauseIfPadLost(int padIndex) {
		if (!pads.get(padIndex).isHasBeenDisConnected()) {
			return;
		}
		var device = PAD_DEVICES.get(padIndex);
		playerInputs.characterOf(device).filter(character -> !playerInputs.hasOtherDevice(character, device))
		        .ifPresent(character -> {
			playerInputs.waitFor(character, device, System.currentTimeMillis());
			gameModelForController.pauseGame();
			gameMessaging.addPadLost(padIndex + 1, character);
		});
	}

	/** C57 : pendant l'attente, la manette qui agit (libre, ou la perdue rebranchée) prend le personnage. */
	private void resumeIfPadActs(int padIndex) {
		var pad = pads.get(padIndex);
		if (pad.isConnected() && hasActivity(pad) && playerInputs.resume(PAD_DEVICES.get(padIndex))) {
			gameModelForController.resumeGame();
		}
	}

	private static boolean hasActivity(XboxRequest pad) {
		return pad.isAButton() || pad.isBButton() || pad.isXButton() || pad.isYButton() || pad.isStart()
		        || pad.isRightLeftStick() || pad.isRightRightStick() || pad.isUpRightStick() || pad.isDownRightStick()
		        || pad.isLeftLeftStick() || pad.isLeftRightStick() || pad.isUpLeftStick() || pad.isDownLeftStick();
	}

	/**
	 * Les déplacements d'une manette (les deux sticks), envoyés au personnage
	 * qu'elle pilote d'après la table de la salle (20.4).
	 */
	private void managePadInGame(XboxRequest pad, InputSource device) {
		if (!pad.isConnected()) {
			return;
		}
		playerInputs.of(device).ifPresent(input -> {
			if (pad.isRightLeftStick() || pad.isRightRightStick()) {
				input.request(GameMainConstants.POINT_RIGHT, device);
			}
			if (pad.isLeftLeftStick() || pad.isLeftRightStick()) {
				input.request(GameMainConstants.POINT_LEFT, device);
			}
			if (pad.isUpLeftStick() || pad.isUpRightStick()) {
				input.request(GameMainConstants.POINT_UP, device);
			}
			if (pad.isDownLeftStick() || pad.isDownRightStick()) {
				input.request(GameMainConstants.POINT_DOWN, device);
			}
		});
	}

	/**
	 * Traduit l'état des deux manettes (déjà lu) en actions sur le jeu. Séparé de
	 * la lecture du matériel pour être testé avec une fausse manette. Les
	 * commandes passent par le modèle ; ce qui est lu (vibrations) vient de la
	 * photo de la partie (4.6).
	 */
	void handleRequests(GameModelForController model, GameSnapshot snapshot) {
		gameModelForController = model;
		localPreferences.setAtLeastOneXboxOneConnected(isOneXboxOneConnected());
		setProgramMessagesAccordingXboxOneConnectionOrDisconnection();
		// dans la salle, la croix choisit un personnage : pas de son ni d'apparence
		if (gameModelForController.isProgramLobby()) {
			for (var i = 0; i < pads.size(); i++) {
				managePadInRoom(pads.get(i), PAD_DEVICES.get(i));
			}
			return;
		}
		// dans le menu, la croix déplace le curseur : pas de son ni d'apparence
		if (gameModelForController.isProgramPresentation()) {
			manageMenuWithPads();
			return;
		}
		manageBothXboxesOneCommon();
		if (gameModelForController.isInGame()) {
			manageBothXboxesOneInGame();
			for (var i = 0; i < pads.size(); i++) {
				pauseIfPadLost(i);
				resumeIfPadActs(i);
				managePadInGame(pads.get(i), PAD_DEVICES.get(i));
			}
			doVibrationsInGame(snapshot);
		} else if (gameModelForController.isGameAskForceEndGame()) {
			manageBothXboxesOneInAskForceEndGame();
		}
	}

	/**
	 * La salle, pour une manette : A la fait entrer, la croix ou le stick gauche
	 * choisissent, ≡ lance la partie, B la retire et ⧉ revient au menu. Débranchée,
	 * elle perd sa place.
	 */
	private void managePadInRoom(XboxRequest pad, InputSource device) {
		if (!pad.isConnected()) {
			localRoom.leave(device);
			return;
		}
		if (pad.isBackPressed()) {
			gameModelForController.leaveLobby();
			return;
		}
		var wasThere = localRoom.contains(device);
		commandsOf(pad).forEach(command -> localRoom.apply(device, command));
		if (pad.isAButton()) {
			localRoom.join(device);
		}
		if (!wasThere && localRoom.contains(device)) {
			vibrate(device); // « c'est bien cette manette »
		}
	}

	private static List<MenuCommand> commandsOf(XboxRequest pad) {
		var commands = new ArrayList<MenuCommand>();
		DIRECTIONS.forEach((command, direction) -> {
			if (direction.test(pad)) {
				commands.add(command);
			}
		});
		if (pad.isStart()) {
			commands.add(MenuCommand.CONFIRM);
		}
		if (pad.isBButton()) {
			commands.add(MenuCommand.BACK);
		}
		return commands;
	}

	private void vibrate(InputSource device) {
		padManager.vibrate(PAD_DEVICES.indexOf(device), 0.4f, 0.4f, 150);
	}

	/** « Quitter la partie ? » : A = oui, quitter ; B = non, continuer. */
	private void manageBothXboxesOneInAskForceEndGame() {
		if (anyPad(XboxRequest::isBButton)) {
			gameModelForController.setInGame();
		}
		if (anyPad(XboxRequest::isAButton)) {
			gameModelForController.forceStopGame();
		}
	}

	private void readXboxOneStates() {
		padManager.update();
		for (var i = 0; i < pads.size(); i++) {
			pads.get(i).readCurrentState(padManager.state(i));
		}
	}

	private void setProgramMessagesAccordingXboxOneConnectionOrDisconnection() {
		if (xboxOneLadybug.isHasBeenConnected()) {
			gameMessaging.addXboxLadybugConnected();
		}
		if (xboxOneLadybug.isHasBeenDisConnected()) {
			gameMessaging.addXboxLadybugDisconnected();
		}
		if (xboxOneUnComputedGhost.isHasBeenConnected()) {
			gameMessaging.addXboxGhostConnected();
		}
		if (xboxOneUnComputedGhost.isHasBeenDisConnected()) {
			gameMessaging.addXboxGhostDisconnected();
		}
	}

	@Override
	public void onApplicationEvent(EventGameModel event) {
		// Manette indisponible (échec du chargement de Jamepad) : rien à lire
		if (!padManager.isAvailable()) {
			return;
		}
		Object obj = event.getSource();
		if (obj instanceof GameModelForController eventGameModelForController) {
			readXboxOneStates();
			handleRequests(eventGameModelForController, event.getSnapshot());
		}
	}
}
