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

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Optional;

import org.springframework.context.ApplicationListener;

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
import com.kycox.game.tools.GameMainConstants;

@GuiComponent
public class KeyboardController extends KeyAdapter implements ApplicationListener<EventGameModel> {
	private final GameModelForController gameModelForController;
	private final GameProperties gameProperties;
	/** Réglages de ce poste (aide, son, debug), écrits sans passer par le modèle (4.5). */
	private final LocalPreferences localPreferences;
	private final GameMessaging gameMessaging;
	/** Les ordres de déplacement vont directement au joueur concerné (5.1). */
	private final PlayerInputs playerInputs;
	/** Le menu d'accueil, montré sur l'écran de présentation. */
	private final DesktopMenu menu;
	/** La salle du poste, montrée avant une partie à plusieurs. */
	private final LocalRoom localRoom;
	/** La dernière photo de la partie ; {@code null} avant le premier battement. */
	private GameSnapshot lastSnapshot;

	public KeyboardController(GameModelForController gameModelForController, GameProperties gameProperties,
	        LocalPreferences localPreferences, GameMessaging gameMessaging, PlayerInputs playerInputs,
	        DesktopMenu menu, LocalRoom localRoom) {
		this.menu = menu;
		this.localRoom = localRoom;
		this.playerInputs = playerInputs;
		this.gameModelForController = gameModelForController;
		this.gameProperties = gameProperties;
		this.localPreferences = localPreferences;
		this.gameMessaging = gameMessaging;
	}

	@Override
	public void keyPressed(KeyEvent e) {
		var keyCode = e.getKeyCode();
		// dans la salle, Entrée lance la partie : elle n'y bascule pas le mode debug
		if (gameModelForController.isProgramLobby()) {
			manageRosterKeys(e.getKeyChar());
			manageKeysInRoom(keyCode);
			return;
		}
		// dans le menu, Entrée valide : elle n'y bascule pas le mode debug
		if (gameModelForController.isProgramPresentation() && applyToMenu(keyCode)) {
			return;
		}
		manageCommonKeys(keyCode);
		if (gameModelForController.isInGame()) {
			manageKeysInGame(keyCode);
		} else if (gameModelForController.isGameAskForceEndGame()) {
			manageKeysInAskEndGame(keyCode);
		}
	}

	private void manageKeysInAskEndGame(int keyCode) {
		switch (keyCode) {
			case KeyEvent.VK_Y, KeyEvent.VK_O -> gameModelForController.forceStopGame();
			case KeyEvent.VK_N -> gameModelForController.setInGame();
		}
	}

	@Override
	public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_F1) {
            localPreferences.setShowHelpForKeys(false);
        }
	}

	private void manageCommonKeys(int keyCode) {
		switch (keyCode) {
			case KeyEvent.VK_F1 -> localPreferences.setShowHelpForKeys(true);
			case KeyEvent.VK_F2 -> gameMessaging.addSoundMode(localPreferences.toggleSound());
			// Mode débug
			case KeyEvent.VK_ENTER -> localPreferences.toggleDebugMode();
			case KeyEvent.VK_F3 -> gameProperties.changeLadybugSkin();
			case KeyEvent.VK_F4 -> gameProperties.changeGhostHeadBand();
			case KeyEvent.VK_F5 -> gameProperties.changeGhostHat();
			case KeyEvent.VK_F7 -> gameModelForController.manageGhostCamouflage();
 		}
	}

	private void manageKeysInGame(int keyCode) {
		switch (keyCode) {
			// déplacements : chaque groupe de touches pilote le personnage que lui donne la table (20.4)
			case KeyEvent.VK_UP -> move(InputSource.KEYBOARD_ARROWS, GameMainConstants.POINT_UP);
			case KeyEvent.VK_DOWN -> move(InputSource.KEYBOARD_ARROWS, GameMainConstants.POINT_DOWN);
			case KeyEvent.VK_LEFT -> move(InputSource.KEYBOARD_ARROWS, GameMainConstants.POINT_LEFT);
			case KeyEvent.VK_RIGHT -> move(InputSource.KEYBOARD_ARROWS, GameMainConstants.POINT_RIGHT);
			case KeyEvent.VK_Z -> move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_UP);
			case KeyEvent.VK_S -> move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_DOWN);
			case KeyEvent.VK_Q -> move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_LEFT);
			case KeyEvent.VK_D -> move(InputSource.KEYBOARD_ZQSD, GameMainConstants.POINT_RIGHT);
			case KeyEvent.VK_I -> move(InputSource.KEYBOARD_IJKL, GameMainConstants.POINT_UP);
			case KeyEvent.VK_K -> move(InputSource.KEYBOARD_IJKL, GameMainConstants.POINT_DOWN);
			case KeyEvent.VK_J -> move(InputSource.KEYBOARD_IJKL, GameMainConstants.POINT_LEFT);
			case KeyEvent.VK_L -> move(InputSource.KEYBOARD_IJKL, GameMainConstants.POINT_RIGHT);
			// Partie en pause
			// P en plus de Pause : la touche Pause n'existe pas sur un clavier Mac (C33)
			case KeyEvent.VK_PAUSE, KeyEvent.VK_P -> gameModelForController.setGameInPause();
			// Arret de la partie
			case KeyEvent.VK_ESCAPE -> gameModelForController.askForceEndGame();
			// Mode lampe allumée
			case KeyEvent.VK_F6 -> gameModelForController.changeLitLampMode();
			// Prototype FPS : vue à la première personne
			case KeyEvent.VK_F8 -> localPreferences.toggleFpsView();
		}
	}

	/**
	 * Les commandes relatives du rendu à la première personne : haut avance dans le sens du
	 * regard, gauche et droite tournent d'un quart de tour, bas fait demi-tour. Les autres
	 * directions (ou les autres touches) ne sont pas traduites.
	 *
	 * @param heading direction vers laquelle regarde la caméra
	 * @param arrow   direction « à l'écran » de la flèche pressée (haut, bas, gauche ou droite)
	 * @return la direction réelle à demander au personnage
	 */
	static com.kycox.game.tools.Position relativeTo(com.kycox.game.tools.Position heading,
	        com.kycox.game.tools.Position arrow) {
		if (GameMainConstants.POINT_LEFT.equals(arrow)) {
			return heading.turnedLeft();
		}
		if (GameMainConstants.POINT_RIGHT.equals(arrow)) {
			return heading.turnedRight();
		}
		if (GameMainConstants.POINT_DOWN.equals(arrow)) {
			return heading.opposite();
		}
		return heading;
	}

	/** Un déplacement, envoyé au personnage que pilote ce groupe de touches (s'il en pilote un). */
	private void move(InputSource keys, com.kycox.game.tools.Position direction) {
		if (playerInputs.resume(keys)) {
			gameModelForController.resumeGame(); // C57 : un appareil libre prend le personnage qui attend
		}
		// en vue FPS, les flèches deviennent relatives au regard ; les autres groupes de touches restent absolus
		var requested = keys == InputSource.KEYBOARD_ARROWS && arrowsFollowTheGaze()
		        ? relativeTo(localPreferences.getFpsHeading(), direction)
		        : direction;
		playerInputs.of(keys).ifPresent(input -> input.request(requested, keys));
	}

	/**
	 * Vrai quand la vue à la première personne est choisie et que la composition de
	 * la partie la permet, même avant que la partie ne soit à l'écran.
	 */
	private boolean arrowsFollowTheGaze() {
		return localPreferences.isFpsView() && lastSnapshot != null && lastSnapshot.allowsFirstPersonView();
	}

	@Override
	public void onApplicationEvent(EventGameModel event) {
		lastSnapshot = event.getSnapshot();
	}

	/** @return vrai si la touche est une commande du menu */
	private boolean applyToMenu(int keyCode) {
		var command = menuCommandOf(keyCode);
		command.ifPresent(menu::apply);
		return command.isPresent();
	}

	private static Optional<MenuCommand> menuCommandOf(int keyCode) {
		return Optional.ofNullable(switch (keyCode) {
			case KeyEvent.VK_UP, KeyEvent.VK_Z, KeyEvent.VK_I -> MenuCommand.UP;
			case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_K -> MenuCommand.DOWN;
			case KeyEvent.VK_LEFT, KeyEvent.VK_Q, KeyEvent.VK_J -> MenuCommand.LEFT;
			case KeyEvent.VK_RIGHT, KeyEvent.VK_D, KeyEvent.VK_L -> MenuCommand.RIGHT;
			case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> MenuCommand.CONFIRM;
			case KeyEvent.VK_ESCAPE, KeyEvent.VK_BACK_SPACE -> MenuCommand.BACK;
			default -> null;
		});
	}

	/**
	 * La salle : chaque groupe de touches (flèches, ZQSD, IJKL) entre par sa
	 * première touche, puis choisit son personnage (gauche, droite) et, s'il
	 * organise, le nombre de Ladybug (haut, bas). Espace fait entrer les flèches,
	 * Entrée lance la partie et Échap revient au menu.
	 */
	/**
	 * « + » et « − » ajoutent et retirent un joueur. Lus par leur caractère : leur
	 * code de touche change d'un clavier à l'autre (« = » est le « + » sans Maj).
	 */
	private void manageRosterKeys(char key) {
		switch (key) {
			case '+', '=' -> localRoom.addKeyboardPlayer();
			case '-' -> localRoom.removeLastPlayer();
			default -> {
			}
		}
	}

	private void manageKeysInRoom(int keyCode) {
		switch (keyCode) {
			case KeyEvent.VK_ENTER -> localRoom.launchFromKeyboard();
			case KeyEvent.VK_ESCAPE -> gameModelForController.leaveLobby();
			case KeyEvent.VK_SPACE -> localRoom.join(InputSource.KEYBOARD_ARROWS);
			case KeyEvent.VK_UP -> localRoom.apply(InputSource.KEYBOARD_ARROWS, MenuCommand.UP);
			case KeyEvent.VK_DOWN -> localRoom.apply(InputSource.KEYBOARD_ARROWS, MenuCommand.DOWN);
			case KeyEvent.VK_LEFT -> localRoom.apply(InputSource.KEYBOARD_ARROWS, MenuCommand.LEFT);
			case KeyEvent.VK_RIGHT -> localRoom.apply(InputSource.KEYBOARD_ARROWS, MenuCommand.RIGHT);
			case KeyEvent.VK_Z -> localRoom.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.UP);
			case KeyEvent.VK_S -> localRoom.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.DOWN);
			case KeyEvent.VK_Q -> localRoom.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.LEFT);
			case KeyEvent.VK_D -> localRoom.apply(InputSource.KEYBOARD_ZQSD, MenuCommand.RIGHT);
			case KeyEvent.VK_I -> localRoom.apply(InputSource.KEYBOARD_IJKL, MenuCommand.UP);
			case KeyEvent.VK_K -> localRoom.apply(InputSource.KEYBOARD_IJKL, MenuCommand.DOWN);
			case KeyEvent.VK_J -> localRoom.apply(InputSource.KEYBOARD_IJKL, MenuCommand.LEFT);
			case KeyEvent.VK_L -> localRoom.apply(InputSource.KEYBOARD_IJKL, MenuCommand.RIGHT);
		}
	}
}
