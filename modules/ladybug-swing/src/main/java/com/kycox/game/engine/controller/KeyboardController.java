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

import org.springframework.context.ApplicationListener;

import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.input.InputSource;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Le clavier pilote le jeu : chaque touche est traduite selon l'écran montré ({@link ControlTarget#phase()}),
 * puis l'ordre part vers la cible des ordres, la salle ou le menu.
 */
@GuiComponent
public class KeyboardController extends KeyAdapter implements ApplicationListener<EventGameModel> {
	/** Où vont les ordres de jeu : pause, quitter, retour au menu. */
	private final ControlTarget target;
	private final GameProperties gameProperties;
	/** Réglages de ce poste (aide, son, debug), écrits sans passer par le modèle (4.5). */
	private final LocalPreferences localPreferences;
	private final GameMessaging gameMessaging;
	/** Les ordres de déplacement vont directement au joueur concerné (5.1). */
	private final PlayerInputs playerInputs;
	/** Les touches du menu d'accueil, montré sur l'écran de présentation. */
	private final MenuKeys menuKeys;
	/** La salle (du poste ou du serveur), montrée avant une partie à plusieurs. */
	private final RoomControls room;
	/** La dernière photo de la partie ; {@code null} avant le premier battement. */
	private GameSnapshot lastSnapshot;

	public KeyboardController(ControlTarget target, GameProperties gameProperties,
	        LocalPreferences localPreferences, GameMessaging gameMessaging, PlayerInputs playerInputs,
	        MenuKeys menuKeys, RoomControls room) {
		this.menuKeys = menuKeys;
		this.room = room;
		this.playerInputs = playerInputs;
		this.target = target;
		this.gameProperties = gameProperties;
		this.localPreferences = localPreferences;
		this.gameMessaging = gameMessaging;
	}

	@Override
	public void keyPressed(KeyEvent e) {
		var keyCode = e.getKeyCode();
		switch (target.phase()) {
			// dans la salle, Entrée lance la partie : elle n'y bascule pas le mode debug
			case ROOM -> {
				manageRosterKeys(e.getKeyChar());
				manageKeysInRoom(keyCode);
			}
			// dans le menu, Entrée valide : elle n'y bascule pas le mode debug
			case MENU -> {
				if (!menuKeys.handle(e)) {
					manageCommonKeys(e.getKeyCode());
				}
			}
			case GAME -> {
				manageCommonKeys(keyCode);
				manageKeysInGame(keyCode);
			}
			case QUIT_QUESTION -> {
				manageCommonKeys(keyCode);
				manageKeysInAskEndGame(keyCode);
			}
			case OTHER -> manageCommonKeys(keyCode);
		}
	}

	private void manageKeysInAskEndGame(int keyCode) {
		switch (keyCode) {
			case KeyEvent.VK_Y, KeyEvent.VK_O -> target.quitGame();
			case KeyEvent.VK_N -> target.continueGame();
		}
	}

	@Override
	public void keyReleased(KeyEvent e) {
		if (e.getKeyCode() == KeyEvent.VK_F1) {
			localPreferences.setShowHelpForKeys(false);
		}
	}

	/** Coupe ou remet le son et l'annonce : touche F2, ou clic sur le haut-parleur du menu. */
	public void toggleSound() {
		gameMessaging.addSoundMode(localPreferences.toggleSound());
	}

	private void manageCommonKeys(int keyCode) {
		switch (keyCode) {
			case KeyEvent.VK_F1 -> localPreferences.setShowHelpForKeys(true);
			case KeyEvent.VK_F2 -> toggleSound();
			// Mode débug
			case KeyEvent.VK_ENTER -> localPreferences.toggleDebugMode();
			case KeyEvent.VK_F3 -> gameProperties.changeLadybugSkin();
			case KeyEvent.VK_F4 -> gameProperties.changeGhostHeadBand();
			case KeyEvent.VK_F5 -> gameProperties.changeGhostHat();
			case KeyEvent.VK_F7 -> target.localGame().ifPresent(LocalGameControls::toggleGhostCamouflage);
		}
	}

	private void manageKeysInGame(int keyCode) {
		// déplacements : chaque groupe de touches pilote le personnage que lui donne la table (20.4)
		DirectionKeys.of(keyCode).ifPresent(key -> move(key.group(), key.point()));
		switch (keyCode) {
			// Partie en pause
			// P en plus de Pause : la touche Pause n'existe pas sur un clavier Mac (C33)
			case KeyEvent.VK_PAUSE, KeyEvent.VK_P -> target.localGame().ifPresent(LocalGameControls::togglePause);
			// Arret de la partie
			case KeyEvent.VK_ESCAPE -> target.askToQuitGame();
			// Mode lampe allumée
			case KeyEvent.VK_F6 -> target.localGame().ifPresent(LocalGameControls::toggleLitLamp);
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
	static Position relativeTo(Position heading, Position arrow) {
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
	private void move(InputSource keys, Position direction) {
		if (playerInputs.resume(keys)) {
			target.localGame().ifPresent(LocalGameControls::resumeGame); // C57 : un appareil libre prend le personnage qui attend
		}
		// en vue FPS, les flèches deviennent relatives au regard ; les autres groupes de touches restent absolus
		var requested = keys == InputSource.KEYBOARD_ARROWS && arrowsFollowTheGaze()
		        ? relativeTo(localPreferences.getFpsHeading(), direction)
		        : direction;
		target.move(keys, requested);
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

	/**
	 * « + » et « − » ajoutent et retirent un joueur. Lus par leur caractère : leur
	 * code de touche change d'un clavier à l'autre (« = » est le « + » sans Maj).
	 */
	private void manageRosterKeys(char key) {
		switch (key) {
			case '+', '=' -> room.addKeyboardPlayer();
			case '-' -> room.removeLastPlayer();
			default -> {
			}
		}
	}

	/**
	 * La salle du serveur : gauche et droite changent de personnage, haut et bas le
	 * nombre de Ladybug, Espace prend un personnage puis dit « prêt », Entrée lance la
	 * partie. La salle du poste se règle à la souris et ignore ces touches. Échap
	 * quitte l'une comme l'autre.
	 */
	private void manageKeysInRoom(int keyCode) {
		DirectionKeys.of(keyCode).ifPresent(key -> room.apply(key.group(), key.direction()));
		switch (keyCode) {
			case KeyEvent.VK_ENTER -> room.launchFromKeyboard();
			case KeyEvent.VK_ESCAPE -> target.leaveRoom();
			case KeyEvent.VK_SPACE -> room.join(InputSource.KEYBOARD_ARROWS);
		}
	}
}
